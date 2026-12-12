package com.sms.fee.service;

import com.sms.fee.api.dto.FeeAdvancedDto.ReminderRuleRequest;
import com.sms.fee.api.dto.FeeAdvancedDto.ReminderRuleResponse;
import com.sms.fee.domain.FeeLedger;
import com.sms.fee.domain.FeeLedgerRepository;
import com.sms.fee.domain.FeeReminderRule;
import com.sms.fee.domain.FeeReminderRuleRepository;
import com.sms.notification.NotificationDispatchRequest;
import com.sms.notification.NotificationInternalApi;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.student.StudentContactInternalApi;
import com.sms.student.StudentContactSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Evaluates unpaid fee ledgers against configurable reminder rules (before due, on due date, overdue)
 * and dispatches deduplicated parent reminders via NotificationInternalApi.
 * Stops immediately once a ledger is PAID or has zero remaining balance.
 */
@Service
@RequiredArgsConstructor
public class FeeReminderService {

    private final FeeLedgerRepository ledgerRepository;
    private final FeeReminderRuleRepository ruleRepository;
    private final StudentContactInternalApi contactInternalApi;
    private final NotificationInternalApi notificationInternalApi;

    @Transactional
    public int processRemindersForDate(LocalDate today) {
        List<FeeReminderRule> rules = ruleRepository.findByActiveTrueOrderByOffsetDaysAsc();
        if (rules.isEmpty()) return 0;

        List<FeeLedger> unpaidLedgers = ledgerRepository.findByStatusIn(List.of("PENDING", "PARTIAL", "OVERDUE"));
        int dispatched = 0;

        for (FeeLedger ledger : unpaidLedgers) {
            if ("PAID".equalsIgnoreCase(ledger.getStatus())
                    || ledger.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            long daysFromDue = ChronoUnit.DAYS.between(ledger.getDueDate(), today);

            for (FeeReminderRule rule : rules) {
                if (daysFromDue != rule.getOffsetDays()) continue;

                Optional<StudentContactSummary> contactOpt = contactInternalApi.getPrimaryContact(ledger.getStudentId());
                if (contactOpt.isEmpty()) continue;

                StudentContactSummary c = contactOpt.get();
                String recipient = resolveConsentedRecipient(c, rule.getChannel());
                if (recipient == null) continue;

                String dedupKey = "FEE_REM:" + ledger.getId() + ":" + rule.getRuleCode() + ":" + rule.getChannel();
                String msg = "Dear " + c.guardianName() + ", fee balance of INR "
                        + ledger.getRemainingAmount().toPlainString() + " for " + c.studentName()
                        + " (Ledger #" + ledger.getId() + ") is due on " + ledger.getDueDate() + ".";

                notificationInternalApi.dispatch(new NotificationDispatchRequest(
                        dedupKey, ledger.getStudentId(), recipient, rule.getChannel(),
                        "FEE_REMINDER", "Fee Payment Reminder", msg
                ));
                dispatched++;
            }
        }
        return dispatched;
    }

    @Transactional
    public ReminderRuleResponse createRule(ReminderRuleRequest req) {
        if (ruleRepository.existsByRuleCodeIgnoreCase(req.ruleCode().trim())) {
            throw new BusinessException("DUPLICATE_RULE_CODE", "Rule already exists: " + req.ruleCode(), HttpStatus.CONFLICT);
        }
        FeeReminderRule saved = ruleRepository.save(FeeReminderRule.builder()
                .ruleCode(req.ruleCode().trim().toUpperCase())
                .offsetDays(req.offsetDays())
                .channel(req.channel().trim().toUpperCase())
                .active(req.active() == null || req.active())
                .build());
        return ReminderRuleResponse.from(saved);
    }

    @Transactional
    public ReminderRuleResponse updateRule(Long id, ReminderRuleRequest req) {
        FeeReminderRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FeeReminderRule", id));
        rule.setOffsetDays(req.offsetDays());
        rule.setChannel(req.channel().trim().toUpperCase());
        if (req.active() != null) rule.setActive(req.active());
        return ReminderRuleResponse.from(ruleRepository.save(rule));
    }

    @Transactional(readOnly = true)
    public List<ReminderRuleResponse> listRules() {
        return ruleRepository.findAll().stream().map(ReminderRuleResponse::from).toList();
    }

    private String resolveConsentedRecipient(StudentContactSummary c, String channel) {
        return switch (channel.toUpperCase()) {
            case "WHATSAPP" -> (c.whatsappConsent() && c.whatsappNumber() != null && !c.whatsappNumber().isBlank()) ? c.whatsappNumber() : null;
            case "SMS" -> (c.smsConsent() && c.phone() != null && !c.phone().isBlank()) ? c.phone() : null;
            case "EMAIL" -> (c.emailConsent() && c.email() != null && !c.email().isBlank()) ? c.email() : null;
            case "IN_APP" -> c.guardianName();
            default -> null;
        };
    }

    @Transactional
    public void deleteRule(Long id) {
        FeeReminderRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FeeReminderRule", id));
        ruleRepository.delete(rule);
    }
}
