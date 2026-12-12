package com.sms.notification.scheduler;

import com.sms.notification.service.NotificationService;
import com.sms.shared.tenant.TenantExecutor;
import com.sms.shared.tenant.TenantMigrationStatus;
import com.sms.shared.tenant.TenantMigrationStatusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRetryScheduler {

    private final TenantMigrationStatusRepository statusRepository;
    private final TenantExecutor tenantExecutor;
    private final NotificationService notificationService;

    @Scheduled(cron = "0 */10 * * * *")
    public void retryFailedNotificationsAcrossTenants() {
        List<TenantMigrationStatus> healthy = statusRepository.findByStatus(TenantMigrationStatus.STATUS_HEALTHY);
        for (TenantMigrationStatus t : healthy) {
            try {
                int retried = tenantExecutor.runAs(t.getSchoolCode(), notificationService::retryDueFailures);
                if (retried > 0) {
                    log.info("Retried {} failed notifications for schoolCode={}", retried, t.getSchoolCode());
                }
            } catch (Exception ex) {
                log.error("Notification retry failed for schoolCode={}: {}", t.getSchoolCode(), ex.getMessage());
            }
        }
    }
}
