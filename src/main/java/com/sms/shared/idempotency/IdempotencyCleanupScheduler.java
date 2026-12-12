package com.sms.shared.idempotency;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Cleans up expired idempotency keys older than 24 hours so the public.idempotency_keys table stays lean.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IdempotencyCleanupScheduler {

    private final IdempotencyKeyRepository repository;

    @Scheduled(cron = "0 30 2 * * *")
    @Transactional
    public void purgeExpiredKeys() {
        Instant cutoff = Instant.now().minus(24, ChronoUnit.HOURS);
        long deleted = repository.deleteByCreatedAtBefore(cutoff);
        if (deleted > 0) {
            log.info("Purged {} expired idempotency keys older than 24h.", deleted);
        }
    }
}
