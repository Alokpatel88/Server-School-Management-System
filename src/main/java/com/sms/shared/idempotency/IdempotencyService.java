package com.sms.shared.idempotency;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyKeyRepository repository;
    private final ObjectMapper objectMapper;

    public <T> T execute(String key, String schoolCode, String endpoint, Object requestPayload,
                         Class<T> responseType, Supplier<T> action) {
        if (key == null || key.isBlank()) {
            throw new BusinessException("IDEMPOTENCY_KEY_REQUIRED", "Idempotency-Key header is required", HttpStatus.BAD_REQUEST);
        }

        String requestHash = sha256(requestPayload);
        IdempotencyKey record;

        try {
            record = repository.saveAndFlush(IdempotencyKey.builder()
                    .idempotencyKey(key)
                    .schoolCode(schoolCode)
                    .endpoint(endpoint)
                    .requestHash(requestHash)
                    .status(IdempotencyKey.STATUS_IN_PROGRESS)
                    .createdAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException ex) {
            IdempotencyKey existing = repository
                    .findByIdempotencyKeyAndSchoolCodeAndEndpoint(key, schoolCode, endpoint)
                    .orElseThrow(() -> ex);

            if (!existing.getRequestHash().equals(requestHash)) {
                throw new BusinessException("IDEMPOTENCY_PAYLOAD_MISMATCH",
                        "Idempotency-Key reused with a different request payload", HttpStatus.UNPROCESSABLE_ENTITY);
            }
            if (IdempotencyKey.STATUS_IN_PROGRESS.equals(existing.getStatus())) {
                throw new BusinessException("IDEMPOTENCY_IN_FLIGHT",
                        "Request with this Idempotency-Key is currently processing", HttpStatus.CONFLICT);
            }
            return deserialize(existing.getResponseBody(), responseType);
        }

        try {
            T result = action.get();
            record.setStatus(IdempotencyKey.STATUS_COMPLETED);
            record.setResponseStatus(HttpStatus.OK.value());
            record.setResponseBody(objectMapper.writeValueAsString(result));
            repository.save(record);
            return result;
        } catch (Exception ex) {
            repository.delete(record);
            if (ex instanceof RuntimeException re) throw re;
            throw new RuntimeException(ex);
        }
    }

    private String sha256(Object payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(json.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash request payload", e);
        }
    }

    private <T> T deserialize(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize cached idempotent response", e);
        }
    }
}
