package com.sms.shared.tenant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantSchemaManager {

    private final DataSource dataSource;
    private final TenantMigrationStatusRepository statusRepository;

    public void createAndMigrateTenant(String schoolCode) {
        String schema = TenantContext.toSchemaName(schoolCode);
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE SCHEMA IF NOT EXISTS \"" + schema + "\"");
        } catch (SQLException e) {
            recordFailure(schoolCode, "Failed to create schema: " + e.getMessage());
            throw new IllegalStateException("Failed to create schema for school: " + schoolCode, e);
        }
        migrateTenant(schoolCode);
    }

    public void migrateTenant(String schoolCode) {
        String schema = TenantContext.toSchemaName(schoolCode);
        try {
            Flyway flyway = Flyway.configure()
                    .dataSource(dataSource)
                    .schemas(schema)
                    .locations("classpath:db/migration/tenant")
                    .baselineOnMigrate(false)
                    .load();

            MigrateResult result = flyway.migrate();
            String version = result.targetSchemaVersion != null ? result.targetSchemaVersion : "0";

            statusRepository.save(TenantMigrationStatus.builder()
                    .schoolCode(schoolCode)
                    .currentVersion(version)
                    .status(TenantMigrationStatus.STATUS_HEALTHY)
                    .lastError(null)
                    .updatedAt(Instant.now())
                    .build());

            log.info("Tenant schema '{}' migrated successfully to version {}", schema, version);
        } catch (Exception ex) {
            log.error("Tenant migration FAILED for schoolCode={}: {}", schoolCode, ex.getMessage(), ex);
            recordFailure(schoolCode, ex.getMessage());
            throw new IllegalStateException("Tenant migration failed for " + schoolCode, ex);
        }
    }

    public void dropSchemaQuietly(String schoolCode) {
        try {
            String schema = TenantContext.toSchemaName(schoolCode);
            try (Connection conn = dataSource.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            }
            statusRepository.deleteById(schoolCode);
        } catch (Exception ex) {
            log.warn("Compensation cleanup failed for schoolCode={}: {}", schoolCode, ex.getMessage());
        }
    }

    public boolean isTenantHealthy(String schoolCode) {
        return statusRepository.findById(schoolCode)
                .map(s -> TenantMigrationStatus.STATUS_HEALTHY.equals(s.getStatus()))
                .orElse(false);
    }

    private void recordFailure(String schoolCode, String error) {
        statusRepository.save(TenantMigrationStatus.builder()
                .schoolCode(schoolCode)
                .status(TenantMigrationStatus.STATUS_UNAVAILABLE)
                .lastError(error)
                .updatedAt(Instant.now())
                .build());
    }
}
