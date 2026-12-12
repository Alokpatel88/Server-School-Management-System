package com.sms.notification.event;

import com.sms.notification.NotificationDispatchRequest;
import com.sms.notification.service.NotificationService;
import com.sms.shared.tenant.TenantExecutor;
import com.sms.student.StudentAbsentEvent;
import com.sms.student.StudentContactInternalApi;
import com.sms.student.StudentContactSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Automated Parent Absence Notification Workflow:
 * 1. Listens to StudentAbsentEvent (after attendance transaction commits).
 * 2. Switches into the event's tenant schema via TenantExecutor.
 * 3. Fetches primary guardian contact & checks channel consent.
 * 4. Dispatches deduplicated notifications (dedupKey = ABSENT:<attendanceId>:<channel>).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StudentAbsentNotificationListener {

    private final TenantExecutor tenantExecutor;
    private final StudentContactInternalApi contactInternalApi;
    private final NotificationService notificationService;

    @ApplicationModuleListener
    public void onStudentAbsent(StudentAbsentEvent event) {
        tenantExecutor.runAs(event.schoolCode(), () -> {
            Optional<StudentContactSummary> contactOpt = contactInternalApi.getPrimaryContact(event.studentId());
            if (contactOpt.isEmpty()) {
                log.info("No parent contact found for absent studentId={}", event.studentId());
                return;
            }

            StudentContactSummary c = contactOpt.get();
            Map<String, String> vars = Map.of(
                    "guardianName", c.guardianName(),
                    "studentName", c.studentName(),
                    "classCode", event.classCode(),
                    "date", event.attendanceDate().toString()
            );
            String fallback = "Dear " + c.guardianName() + ", " + c.studentName()
                    + " (Class " + event.classCode() + ") was marked ABSENT on " + event.attendanceDate() + ".";

            // Always log an IN_APP alert
            String inAppBody = notificationService.renderTemplate("STUDENT_ABSENT", "IN_APP", "EN", vars, fallback);
            notificationService.dispatch(new NotificationDispatchRequest(
                    "ABSENT:" + event.attendanceId() + ":IN_APP",
                    event.studentId(), c.guardianName(), "IN_APP", "STUDENT_ABSENT",
                    "Attendance Alert", inAppBody
            ));

            // WhatsApp if consented
            if (c.whatsappConsent() && c.whatsappNumber() != null && !c.whatsappNumber().isBlank()) {
                String waBody = notificationService.renderTemplate("STUDENT_ABSENT", "WHATSAPP", "EN", vars, fallback);
                notificationService.dispatch(new NotificationDispatchRequest(
                        "ABSENT:" + event.attendanceId() + ":WHATSAPP",
                        event.studentId(), c.whatsappNumber(), "WHATSAPP", "STUDENT_ABSENT",
                        "Attendance Alert", waBody
                ));
            }

            // SMS if consented
            if (c.smsConsent() && c.phone() != null && !c.phone().isBlank()) {
                String smsBody = notificationService.renderTemplate("STUDENT_ABSENT", "SMS", "EN", vars, fallback);
                notificationService.dispatch(new NotificationDispatchRequest(
                        "ABSENT:" + event.attendanceId() + ":SMS",
                        event.studentId(), c.phone(), "SMS", "STUDENT_ABSENT",
                        "Attendance Alert", smsBody
                ));
            }
        });
    }
}
