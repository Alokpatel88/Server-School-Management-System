package com.sms.fee.api;

import com.sms.fee.api.dto.FeeAdvancedDto.ReminderRuleRequest;
import com.sms.fee.api.dto.FeeAdvancedDto.ReminderRuleResponse;
import com.sms.fee.service.FeeReminderService;
import com.sms.shared.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/fee-reminders")
@RequiredArgsConstructor
public class FeeReminderController {

    private final FeeReminderService reminderService;

    @GetMapping("/rules")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<List<ReminderRuleResponse>> listRules() {
        return ApiResponse.ok(reminderService.listRules());
    }

    @PostMapping("/rules")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<ReminderRuleResponse> createRule(@Valid @RequestBody ReminderRuleRequest request) {
        return ApiResponse.ok("Reminder rule created", reminderService.createRule(request));
    }

    @PutMapping("/rules/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<ReminderRuleResponse> updateRule(
            @PathVariable Long id,
            @Valid @RequestBody ReminderRuleRequest request) {
        return ApiResponse.ok("Reminder rule updated", reminderService.updateRule(id, request));
    }

    @PostMapping("/run-now")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<Integer> runNow(@RequestParam(required = false) LocalDate date) {
        int count = reminderService.processRemindersForDate(date != null ? date : LocalDate.now());
        return ApiResponse.ok("Dispatched " + count + " fee reminders", count);
    }

    @DeleteMapping("/rules/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<Void> deleteRule(@PathVariable Long id) {
        reminderService.deleteRule(id);
        return ApiResponse.ok("Reminder rule deleted", null);
    }
}
