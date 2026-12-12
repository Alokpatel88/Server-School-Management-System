package com.sms.notification.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Configurable SMS Gateway provider (MSG91 / Twilio / custom HTTP webhook).
 * Safely degrades to UNCONFIGURED when credentials are absent.
 */
@Slf4j
@Component
public class SmsNotificationProvider implements NotificationChannelProvider {

    private final String apiUrl;
    private final String apiKey;
    private final RestClient restClient;

    public SmsNotificationProvider(
            @Value("${app.notifications.sms.api-url:}") String apiUrl,
            @Value("${app.notifications.sms.api-key:}") String apiKey) {
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.restClient = RestClient.create();
    }

    @Override
    public String channel() {
        return "SMS";
    }

    @Override
    public DeliveryResult send(String recipient, String subject, String messageBody) {
        if (apiUrl == null || apiUrl.isBlank() || apiKey == null || apiKey.isBlank()) {
            return DeliveryResult.unconfigured("SMS provider credentials not configured (SMS_API_URL / SMS_API_KEY)");
        }
        try {
            String resp = restClient.post()
                    .uri(apiUrl)
                    .header("authkey", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("mobile", recipient, "message", messageBody))
                    .retrieve()
                    .body(String.class);
            return DeliveryResult.sent(resp != null ? resp : "200 OK");
        } catch (Exception ex) {
            log.warn("SMS dispatch failed for {}: {}", recipient, ex.getMessage());
            return DeliveryResult.failed(ex.getMessage());
        }
    }
}
