package com.sms.shared.tenant;

import java.util.regex.Pattern;

public final class TenantContext {

    public static final String PUBLIC_SCHEMA = "public";
    private static final Pattern SCHOOL_CODE_PATTERN = Pattern.compile("^[a-z0-9_]{2,33}$");
    private static final Pattern SCHEMA_NAME_PATTERN = Pattern.compile("^tenant_[a-z0-9_]{2,33}$");

    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setTenant(String schoolCode) {
        if (schoolCode == null || schoolCode.isBlank()) {
            CURRENT_TENANT.remove();
            return;
        }
        String normalized = schoolCode.trim().toLowerCase();
        if (PUBLIC_SCHEMA.equals(normalized)) {
            CURRENT_TENANT.set(PUBLIC_SCHEMA);
            return;
        }
        if (!isValidSchoolCode(normalized)) {
            throw new IllegalArgumentException("Invalid school code: " + schoolCode);
        }
        CURRENT_TENANT.set(normalized);
    }

    public static String getCurrentTenant() {
        String tenant = CURRENT_TENANT.get();
        return (tenant == null || tenant.isBlank()) ? PUBLIC_SCHEMA : tenant;
    }

    public static String getCurrentSchema() {
        String tenant = getCurrentTenant();
        return PUBLIC_SCHEMA.equals(tenant) ? PUBLIC_SCHEMA : toSchemaName(tenant);
    }

    public static boolean isValidSchoolCode(String schoolCode) {
        return schoolCode != null && SCHOOL_CODE_PATTERN.matcher(schoolCode.trim().toLowerCase()).matches();
    }

    public static String toSchemaName(String schoolCode) {
        if (!isValidSchoolCode(schoolCode)) {
            throw new IllegalArgumentException("Invalid school code for schema: " + schoolCode);
        }
        String schema = "tenant_" + schoolCode.trim().toLowerCase();
        if (!SCHEMA_NAME_PATTERN.matcher(schema).matches()) {
            throw new IllegalArgumentException("Invalid schema name: " + schema);
        }
        return schema;
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }
}
