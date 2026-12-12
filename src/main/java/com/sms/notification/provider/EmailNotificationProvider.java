package com.sms.notification.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Configurable Transactional Email API provider (Resend / SendGrid / Mailgun HTTP API).
 * Safely degrades to UNCONFIGURED when credentials are absent.
 */
@Slf4j
@Component
public class EmailNotificationProvider implements NotificationChannelProvider {

    private final String apiUrl;
    private final String apiKey;
    private final String fromEmail;
    private final RestClient restClient;

    public EmailNotificationProvider(
            @Value("${app.notifications.email.api-url:}") String apiUrl,
            @Value("${app.notifications.email.api-key:}") String apiKey,
            @Value("${app.notifications.email.from:noreply@smserp.local}") String fromEmail) {
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
        this.restClient = RestClient.create();
    }

    @Override
    public String channel() {
        return "EMAIL";
    }

    @Override
    public DeliveryResult send(String recipient, String subject, String messageBody) {
        if (apiUrl == null || apiUrl.isBlank() || apiKey == null || apiKey.isBlank()) {
            return DeliveryResult.unconfigured("Email provider credentials not configured (EMAIL_API_URL / EMAIL_API_KEY)");
        }
        try {
            String resp = restClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("from", fromEmail, "to", recipient, "subject", subject != null ? subject : "School Update", "text", messageBody))
                    .retrieve()
                    .body(String.class);
            return DeliveryResult.sent(resp != null ? resp : "200 OK");
        } catch (Exception ex) {
            log.warn("Email dispatch failed for {}: {}", recipient, ex.getMessage());
            return DeliveryResult.failed(ex.getMessage());
        }
    }
}
