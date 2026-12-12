package com.sms.fee.scheduler;

import com.sms.fee.service.FeeLedgerService;
import com.sms.shared.tenant.TenantExecutor;
import com.sms.shared.tenant.TenantMigrationStatus;
import com.sms.shared.tenant.TenantMigrationStatusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class FeeScheduler {

    private final TenantMigrationStatusRepository statusRepository;
    private final TenantExecutor tenantExecutor;
    private final FeeLedgerService feeLedgerService;

    @Scheduled(cron = "0 15 0 * * *")
    public void markOverdueFeesAcrossAllTenants() {
        List<TenantMigrationStatus> healthyTenants =
                statusRepository.findByStatus(TenantMigrationStatus.STATUS_HEALTHY);
        LocalDate today = LocalDate.now();

        log.info("Starting overdue fee scan for {} healthy tenants.", healthyTenants.size());
        for (TenantMigrationStatus tenant : healthyTenants) {
            String schoolCode = tenant.getSchoolCode();
            try {
                int updated = tenantExecutor.runAs(schoolCode, () -> feeLedgerService.markOverdueFees(today));
                log.info("Marked {} overdue ledgers for schoolCode={}", updated, schoolCode);
            } catch (Exception ex) {
                log.error("Overdue fee scan failed for schoolCode={}: {}", schoolCode, ex.getMessage(), ex);
            }
        }
    }
}
