package com.sms.shared.tenant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TenantMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final TenantSchemaManager schemaManager;

    @Override
    public void run(ApplicationArguments args) {
        List<String> activeSchools = jdbcTemplate.queryForList(
                "SELECT school_code FROM public.schools WHERE deleted = FALSE AND status = 'ACTIVE'",
                String.class
        );

        log.info("Starting Flyway tenant migrations for {} active schools...", activeSchools.size());
        for (String schoolCode : activeSchools) {
            try {
                schemaManager.migrateTenant(schoolCode);
            } catch (Exception ex) {
                log.error("Continuing startup despite migration failure for schoolCode={}", schoolCode);
            }
        }
    }
}
