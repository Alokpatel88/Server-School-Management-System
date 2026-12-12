package com.sms.fee.event;

import com.sms.fee.service.FeeLedgerService;
import com.sms.shared.tenant.TenantExecutor;
import com.sms.student.StudentEnrolledEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudentEnrolledListener {

    private final TenantExecutor tenantExecutor;
    private final FeeLedgerService feeLedgerService;

    @ApplicationModuleListener
    public void onStudentEnrolled(StudentEnrolledEvent event) {
        tenantExecutor.runAs(event.schoolCode(), () -> {
            log.info("Creating initial fee ledgers for studentId={} in class={}", event.studentId(), event.classId());
            feeLedgerService.createInitialLedgersForStudent(
                    event.studentId(), event.classId(), event.academicYearId()
            );
        });
    }
}
