package com.sms.shared.tenant;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class TenantExecutor {

    public void runAs(String schoolCode, Runnable task) {
        runAs(schoolCode, () -> {
            task.run();
            return null;
        });
    }

    public <T> T runAs(String schoolCode, Supplier<T> task) {
        String previousTenant = TenantContext.getCurrentTenant();
        String previousMdcTenant = MDC.get("tenantId");
        try {
            TenantContext.setTenant(schoolCode);
            MDC.put("tenantId", schoolCode);
            return task.get();
        } finally {
            if (TenantContext.PUBLIC_SCHEMA.equals(previousTenant)) {
                TenantContext.clear();
            } else {
                TenantContext.setTenant(previousTenant);
            }
            if (previousMdcTenant == null) {
                MDC.remove("tenantId");
            } else {
                MDC.put("tenantId", previousMdcTenant);
            }
        }
    }
}
