package com.sms.student;

import java.util.Optional;

/**
 * PUBLIC MODULE API (Spring Modulith Root Package).
 * Allows notification & fee-reminder modules to fetch primary parent contact
 * and channel consent flags without accessing student repositories directly.
 */
public interface StudentContactInternalApi {
    Optional<StudentContactSummary> getPrimaryContact(Long studentId);
}
