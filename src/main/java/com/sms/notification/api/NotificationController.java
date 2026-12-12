package com.sms.notification.api;

import com.sms.notification.api.dto.NotificationDto.*;
import com.sms.notification.service.NotificationService;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping("/templates")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<TemplateResponse> createTemplate(@Valid @RequestBody TemplateRequest request) {
        return ApiResponse.ok("Template created", notificationService.saveTemplate(request));
    }

    @PutMapping("/templates/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<TemplateResponse> updateTemplate(@PathVariable Long id, @Valid @RequestBody TemplateRequest request) {
        return ApiResponse.ok("Template updated", notificationService.updateTemplate(id, request));
    }

    @GetMapping("/templates")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<List<TemplateResponse>> listTemplates() {
        return ApiResponse.ok(notificationService.listTemplates());
    }

    @PostMapping("/send")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<LogResponse> sendManual(@Valid @RequestBody ManualSendRequest request) {
        return ApiResponse.ok("Notification processed", notificationService.sendManual(request));
    }

    @GetMapping("/logs")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER', 'ACCOUNTANT')")
    public ApiResponse<PageResponse<LogResponse>> listLogs(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long studentId,
            Pageable pageable) {
        return ApiResponse.ok(notificationService.listLogs(status, studentId, pageable));
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<LogResponse> retry(@PathVariable Long id) {
        return ApiResponse.ok("Notification retry attempted", notificationService.retryNow(id));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<NotificationStatsResponse> stats() {
        return ApiResponse.ok(notificationService.getStats());
    }
}
