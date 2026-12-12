package com.sms.shared.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {
    Optional<IdempotencyKey> findByIdempotencyKeyAndSchoolCodeAndEndpoint(
            String idempotencyKey, String schoolCode, String endpoint);

    long deleteByCreatedAtBefore(Instant cutoff);
}
