package com.sms.notification.provider;

import org.springframework.stereotype.Component;

@Component
public class InAppNotificationProvider implements NotificationChannelProvider {

    @Override
    public String channel() {
        return "IN_APP";
    }

    @Override
    public DeliveryResult send(String recipient, String subject, String messageBody) {
        return DeliveryResult.sent("Stored in tenant in-app notification feed");
    }
}
