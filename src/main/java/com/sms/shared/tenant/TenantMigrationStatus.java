package com.sms.shared.tenant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "tenant_migration_status", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantMigrationStatus {

    public static final String STATUS_HEALTHY = "HEALTHY";
    public static final String STATUS_UNAVAILABLE = "UNAVAILABLE";

    @Id
    @Column(name = "school_code", length = 40)
    private String schoolCode;

    @Column(name = "current_version", length = 50)
    private String currentVersion;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
