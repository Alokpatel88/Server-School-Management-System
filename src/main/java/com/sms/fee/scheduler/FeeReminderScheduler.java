package com.sms.fee.scheduler;

import com.sms.fee.service.FeeReminderService;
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
public class FeeReminderScheduler {

    private final TenantMigrationStatusRepository statusRepository;
    private final TenantExecutor tenantExecutor;
    private final FeeReminderService feeReminderService;

    /** Runs daily at 08:30 AM across all healthy school tenants */
    @Scheduled(cron = "0 30 8 * * *")
    public void runDailyFeeReminders() {
        List<TenantMigrationStatus> healthy = statusRepository.findByStatus(TenantMigrationStatus.STATUS_HEALTHY);
        LocalDate today = LocalDate.now();
        for (TenantMigrationStatus t : healthy) {
            try {
                int sent = tenantExecutor.runAs(t.getSchoolCode(), () -> feeReminderService.processRemindersForDate(today));
                if (sent > 0) {
                    log.info("Dispatched {} fee reminders for schoolCode={}", sent, t.getSchoolCode());
                }
            } catch (Exception ex) {
                log.error("Fee reminder job failed for schoolCode={}: {}", t.getSchoolCode(), ex.getMessage());
            }
        }
    }
}
