package com.sms.notification.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Meta WhatsApp Business Cloud API provider.
 * Safely degrades to UNCONFIGURED if credentials are not provided in environment variables.
 */
@Slf4j
@Component
public class WhatsAppNotificationProvider implements NotificationChannelProvider {

    private final String apiUrl;
    private final String accessToken;
    private final RestClient restClient;

    public WhatsAppNotificationProvider(
            @Value("${app.notifications.whatsapp.api-url:}") String apiUrl,
            @Value("${app.notifications.whatsapp.access-token:}") String accessToken) {
        this.apiUrl = apiUrl;
        this.accessToken = accessToken;
        this.restClient = RestClient.create();
    }

    @Override
    public String channel() {
        return "WHATSAPP";
    }

    @Override
    public DeliveryResult send(String recipient, String subject, String messageBody) {
        if (apiUrl == null || apiUrl.isBlank() || accessToken == null || accessToken.isBlank()) {
            return DeliveryResult.unconfigured("WhatsApp provider credentials not configured (WHATSAPP_API_URL / WHATSAPP_ACCESS_TOKEN)");
        }
        try {
            Map<String, Object> payload = Map.of(
                    "messaging_product", "whatsapp",
                    "to", recipient,
                    "type", "text",
                    "text", Map.of("body", messageBody)
            );
            String resp = restClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            return DeliveryResult.sent(resp != null ? resp : "200 OK");
        } catch (Exception ex) {
            log.warn("WhatsApp dispatch failed for {}: {}", recipient, ex.getMessage());
            return DeliveryResult.failed(ex.getMessage());
        }
    }
}
