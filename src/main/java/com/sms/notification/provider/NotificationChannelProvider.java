package com.sms.notification.provider;

/**
 * Abstraction for outbound notification channels.
 * Providers can be swapped without modifying notification business logic.
 */
public interface NotificationChannelProvider {

    String channel();

    DeliveryResult send(String recipient, String subject, String messageBody);

    record DeliveryResult(Status status, String providerResponse) {
        public enum Status { SENT, FAILED, UNCONFIGURED }

        public static DeliveryResult sent(String response) {
            return new DeliveryResult(Status.SENT, response);
        }

        public static DeliveryResult failed(String reason) {
            return new DeliveryResult(Status.FAILED, reason);
        }

        public static DeliveryResult unconfigured(String reason) {
            return new DeliveryResult(Status.UNCONFIGURED, reason);
        }
    }
}
