package com.sms.notification.service;

import com.sms.notification.NotificationDispatchRequest;
import com.sms.notification.NotificationInternalApi;
import com.sms.notification.api.dto.NotificationDto.*;
import com.sms.notification.domain.NotificationLog;
import com.sms.notification.domain.NotificationLogRepository;
import com.sms.notification.domain.NotificationTemplate;
import com.sms.notification.domain.NotificationTemplateRepository;
import com.sms.notification.provider.NotificationChannelProvider;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class NotificationService implements NotificationInternalApi {

    private static final int MAX_RETRIES = 3;

    private final NotificationLogRepository logRepository;
    private final NotificationTemplateRepository templateRepository;
    private final Map<String, NotificationChannelProvider> providersByChannel;

    public NotificationService(
            NotificationLogRepository logRepository,
            NotificationTemplateRepository templateRepository,
            List<NotificationChannelProvider> providers) {
        this.logRepository = logRepository;
        this.templateRepository = templateRepository;
        this.providersByChannel = providers.stream()
                .collect(Collectors.toMap(p -> p.channel().toUpperCase(), Function.identity()));
    }

    /**
     * Deduplicated notification dispatch: if dedupKey already exists, silently skips
     * so duplicate absence or fee reminders are never sent twice.
     */
    @Override
    @Transactional
    public void dispatch(NotificationDispatchRequest req) {
        if (req.dedupKey() != null && logRepository.existsByDedupKey(req.dedupKey())) {
            log.debug("Skipping duplicate notification with dedupKey={}", req.dedupKey());
            return;
        }
        String key = (req.dedupKey() != null && !req.dedupKey().isBlank())
                ? req.dedupKey()
                : "MANUAL:" + UUID.randomUUID();
        String channel = req.channel().trim().toUpperCase();

        NotificationLog entry = logRepository.save(NotificationLog.builder()
                .dedupKey(key)
                .studentId(req.studentId())
                .recipient(req.recipient().trim())
                .channel(channel)
                .notificationType(req.notificationType().trim().toUpperCase())
                .subject(req.subject())
                .messageBody(req.messageBody())
                .status(NotificationLog.STATUS_PENDING)
                .retryCount(0)
                .build());

        attemptDelivery(entry);
    }

    @Transactional
    public LogResponse sendManual(ManualSendRequest req) {
        String key = "MANUAL:" + UUID.randomUUID();
        dispatch(new NotificationDispatchRequest(
                key, req.studentId(), req.recipient(), req.channel(),
                req.notificationType(), req.subject(), req.messageBody()
        ));
        return logRepository.findAllByOrderByCreatedAtDesc(Pageable.ofSize(1))
                .getContent().stream().findFirst().map(LogResponse::from).orElseThrow();
    }

    @Transactional
    public LogResponse retryNow(Long logId) {
        NotificationLog entry = logRepository.findById(logId)
                .orElseThrow(() -> new ResourceNotFoundException("NotificationLog", logId));
        attemptDelivery(entry);
        return LogResponse.from(entry);
    }

    @Transactional
    public int retryDueFailures() {
        List<NotificationLog> due = logRepository
                .findTop50ByStatusAndRetryCountLessThanAndNextRetryAtBeforeOrderByCreatedAtAsc(
                        NotificationLog.STATUS_FAILED, MAX_RETRIES, Instant.now());
        for (NotificationLog entry : due) {
            attemptDelivery(entry);
        }
        return due.size();
    }

    public String renderTemplate(String templateCode, String channel, String language, Map<String, String> vars, String fallback) {
        String body = templateRepository
                .findByTemplateCodeIgnoreCaseAndChannelIgnoreCaseAndLanguageIgnoreCaseAndActiveTrue(
                        templateCode, channel, language != null ? language : "EN")
                .map(NotificationTemplate::getBodyTemplate)
                .orElse(fallback);
        String rendered = body;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            rendered = rendered.replace("{{" + e.getKey() + "}}", e.getValue() != null ? e.getValue() : "");
        }
        return rendered;
    }

    // --- Templates CRUD ---
    @Transactional
    public TemplateResponse saveTemplate(TemplateRequest req) {
        NotificationTemplate saved = templateRepository.save(NotificationTemplate.builder()
                .templateCode(req.templateCode().trim().toUpperCase())
                .channel(req.channel().trim().toUpperCase())
                .language(req.language() != null && !req.language().isBlank() ? req.language().trim().toUpperCase() : "EN")
                .subject(req.subject())
                .bodyTemplate(req.bodyTemplate())
                .active(req.active() == null || req.active())
                .build());
        return TemplateResponse.from(saved);
    }

    @Transactional
    public TemplateResponse updateTemplate(Long id, TemplateRequest req) {
        NotificationTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("NotificationTemplate", id));
        t.setSubject(req.subject());
        t.setBodyTemplate(req.bodyTemplate());
        if (req.active() != null) t.setActive(req.active());
        return TemplateResponse.from(templateRepository.save(t));
    }

    @Transactional(readOnly = true)
    public List<TemplateResponse> listTemplates() {
        return templateRepository.findAll().stream().map(TemplateResponse::from).toList();
    }

    // --- Logs & Dashboard Stats ---
    @Transactional(readOnly = true)
    public PageResponse<LogResponse> listLogs(String status, Long studentId, Pageable pageable) {
        Page<NotificationLog> page;
        if (studentId != null) {
            page = logRepository.findByStudentIdOrderByCreatedAtDesc(studentId, pageable);
        } else if (status != null && !status.isBlank()) {
            page = logRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase(), pageable);
        } else {
            page = logRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        return PageResponse.from(page.map(LogResponse::from));
    }

    @Transactional(readOnly = true)
    public NotificationStatsResponse getStats() {
        return new NotificationStatsResponse(
                logRepository.countByStatus(NotificationLog.STATUS_SENT),
                logRepository.countByStatus(NotificationLog.STATUS_FAILED),
                logRepository.countByStatus(NotificationLog.STATUS_SKIPPED_UNCONFIGURED),
                logRepository.countByStatus(NotificationLog.STATUS_PENDING)
        );
    }

    private void attemptDelivery(NotificationLog entry) {
        NotificationChannelProvider provider = providersByChannel.get(entry.getChannel().toUpperCase());
        if (provider == null) {
            entry.setStatus(NotificationLog.STATUS_SKIPPED_UNCONFIGURED);
            entry.setProviderResponse("No provider registered for channel: " + entry.getChannel());
            logRepository.save(entry);
            return;
        }

        NotificationChannelProvider.DeliveryResult result =
                provider.send(entry.getRecipient(), entry.getSubject(), entry.getMessageBody());

        switch (result.status()) {
            case SENT -> {
                entry.setStatus(NotificationLog.STATUS_SENT);
                entry.setProviderResponse(result.providerResponse());
                entry.setSentAt(Instant.now());
                entry.setNextRetryAt(null);
            }
            case UNCONFIGURED -> {
                entry.setStatus(NotificationLog.STATUS_SKIPPED_UNCONFIGURED);
                entry.setProviderResponse(result.providerResponse());
                entry.setNextRetryAt(null);
            }
            case FAILED -> {
                entry.setStatus(NotificationLog.STATUS_FAILED);
                entry.setProviderResponse(result.providerResponse());
                entry.setRetryCount(entry.getRetryCount() + 1);
                // Exponential backoff: 10m, 30m, 60m
                long delayMinutes = entry.getRetryCount() == 1 ? 10 : (entry.getRetryCount() == 2 ? 30 : 60);
                entry.setNextRetryAt(Instant.now().plus(delayMinutes, ChronoUnit.MINUTES));
            }
        }
        logRepository.save(entry);
    }
}
