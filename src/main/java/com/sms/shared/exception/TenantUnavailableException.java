package com.sms.shared.exception;

import org.springframework.http.HttpStatus;

public class TenantUnavailableException extends BusinessException {
    public TenantUnavailableException(String schoolCode) {
        super("TENANT_UNAVAILABLE", "School service temporarily unavailable: " + schoolCode, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
