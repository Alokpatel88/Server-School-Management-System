package com.sms.shared.tenant;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TenantMigrationStatusRepository extends JpaRepository<TenantMigrationStatus, String> {
    List<TenantMigrationStatus> findByStatus(String status);
}
