package com.sms.notification.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {
    Optional<NotificationTemplate> findByTemplateCodeIgnoreCaseAndChannelIgnoreCaseAndLanguageIgnoreCaseAndActiveTrue(
            String templateCode, String channel, String language);
}
