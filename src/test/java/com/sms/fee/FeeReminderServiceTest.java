package com.sms.fee;

import com.sms.fee.domain.FeeLedger;
import com.sms.fee.domain.FeeLedgerRepository;
import com.sms.fee.domain.FeeReminderRule;
import com.sms.fee.domain.FeeReminderRuleRepository;
import com.sms.fee.service.FeeReminderService;
import com.sms.notification.NotificationDispatchRequest;
import com.sms.notification.NotificationInternalApi;
import com.sms.student.StudentContactInternalApi;
import com.sms.student.StudentContactSummary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeeReminderServiceTest {

    @Mock private FeeLedgerRepository ledgerRepository;
    @Mock private FeeReminderRuleRepository ruleRepository;
    @Mock private StudentContactInternalApi contactInternalApi;
    @Mock private NotificationInternalApi notificationInternalApi;

    @InjectMocks private FeeReminderService reminderService;

    @Test
    void dispatchesReminderOnMatchingOffsetAndSkipsPaidLedgers() {
        LocalDate today = LocalDate.of(2026, 12, 11);
        FeeReminderRule onDueRule = FeeReminderRule.builder().id(1L).ruleCode("ON_DUE_DATE").offsetDays(0).channel("WHATSAPP").active(true).build();
        FeeLedger unpaid = FeeLedger.builder()
                .id(10L).studentId(100L).dueAmount(new BigDecimal("5000.00"))
                .discountAmount(new BigDecimal("500.00")).lateFeeAmount(BigDecimal.ZERO)
                .paidAmount(BigDecimal.ZERO).status("PENDING").dueDate(today).build();
        FeeLedger paid = FeeLedger.builder()
                .id(11L).studentId(101L).dueAmount(new BigDecimal("5000.00"))
                .paidAmount(new BigDecimal("5000.00")).status("PAID").dueDate(today).build();

        when(ruleRepository.findByActiveTrueOrderByOffsetDaysAsc()).thenReturn(List.of(onDueRule));
        when(ledgerRepository.findByStatusIn(any())).thenReturn(List.of(unpaid, paid));
        when(contactInternalApi.getPrimaryContact(100L)).thenReturn(Optional.of(
                new StudentContactSummary(100L, "Aarav", "FATHER", "Rajesh", "9876543210", "9876543210", "r@test.com", true, true, true)
        ));

        int count = reminderService.processRemindersForDate(today);

        assertThat(count).isEqualTo(1);
        assertThat(unpaid.getRemainingAmount()).isEqualByComparingTo(new BigDecimal("4500.00"));
        verify(notificationInternalApi, times(1)).dispatch(any(NotificationDispatchRequest.class));
    }
}
