package com.sms.fee;

import com.sms.fee.api.dto.PaymentResponse;
import com.sms.fee.api.dto.RecordPaymentRequest;
import com.sms.fee.domain.FeeLedger;
import com.sms.fee.domain.FeeLedgerRepository;
import com.sms.fee.domain.Payment;
import com.sms.fee.domain.PaymentRepository;
import com.sms.fee.service.FeeLedgerService;
import com.sms.fee.service.PaymentService;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.idempotency.IdempotencyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private FeeLedgerRepository ledgerRepository;
    @Mock
    private FeeLedgerService feeLedgerService;
    @Mock
    private IdempotencyService idempotencyService;
    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void recordsFullPaymentAndSyncsStudentSummary() {
        FeeLedger ledger = FeeLedger.builder()
                .id(10L).studentId(100L).dueAmount(new BigDecimal("5000.00"))
                .paidAmount(BigDecimal.ZERO).status("PENDING").build();

        when(ledgerRepository.findById(10L)).thenReturn(Optional.of(ledger));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        PaymentResponse response = paymentService.recordPaymentInternal(
                new RecordPaymentRequest(10L, new BigDecimal("5000.00"), "UPI", "TXN-1"));

        assertThat(response.id()).isEqualTo(99L);
        assertThat(ledger.getStatus()).isEqualTo("PAID");
        verify(feeLedgerService).syncStudentFeeSummary(100L);
    }

    @Test
    void rejectsOverpayment() {
        FeeLedger ledger = FeeLedger.builder()
                .id(11L).studentId(100L).dueAmount(new BigDecimal("5000.00"))
                .paidAmount(new BigDecimal("4000.00")).status("PARTIAL").build();

        when(ledgerRepository.findById(11L)).thenReturn(Optional.of(ledger));

        assertThatThrownBy(() -> paymentService.recordPaymentInternal(
                new RecordPaymentRequest(11L, new BigDecimal("1500.00"), "CASH", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("exceeds remaining due");
    }

    @Test
    void reversesPaymentAndRestoresLedgerBalance() {
        Payment original = Payment.builder()
                .id(50L).ledgerId(10L).studentId(100L)
                .amount(new BigDecimal("2000.00")).paymentMode("UPI").reversal(false).build();
        FeeLedger ledger = FeeLedger.builder()
                .id(10L).studentId(100L).dueAmount(new BigDecimal("5000.00"))
                .paidAmount(new BigDecimal("2000.00")).status("PARTIAL").build();

        when(paymentRepository.findById(50L)).thenReturn(Optional.of(original));
        when(paymentRepository.existsByReversedPaymentId(50L)).thenReturn(false);
        when(ledgerRepository.findById(10L)).thenReturn(Optional.of(ledger));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponse rev = paymentService.reversePayment(50L);

        assertThat(rev.reversal()).isTrue();
        assertThat(rev.amount()).isEqualByComparingTo(new BigDecimal("-2000.00"));
        assertThat(ledger.getStatus()).isEqualTo("PENDING");
        verify(feeLedgerService).syncStudentFeeSummary(100L);
    }
}
