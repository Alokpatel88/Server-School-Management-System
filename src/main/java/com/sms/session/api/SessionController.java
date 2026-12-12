package com.sms.session.api;

import com.sms.session.api.dto.SessionDto.*;
import com.sms.session.service.SessionService;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import com.sms.student.SessionAttendanceSummary;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<SessionResponse> create(@Valid @RequestBody SessionRequest request) {
        return ApiResponse.ok("Session scheduled successfully", sessionService.create(request));
    }

    @GetMapping
    public ApiResponse<PageResponse<SessionResponse>> list(
            @RequestParam(required = false) String classCode,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            Pageable pageable) {
        return ApiResponse.ok(sessionService.list(classCode, teacherId, status, fromDate, toDate, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<SessionResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(sessionService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<SessionResponse> update(@PathVariable Long id, @Valid @RequestBody SessionRequest request) {
        return ApiResponse.ok("Session updated", sessionService.update(id, request));
    }

    @PatchMapping("/{id}/reschedule")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<SessionResponse> reschedule(
            @PathVariable Long id,
            @Valid @RequestBody RescheduleSessionRequest request) {
        return ApiResponse.ok("Session rescheduled", sessionService.reschedule(id, request));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<SessionResponse> cancel(
            @PathVariable Long id,
            @RequestBody(required = false) CancelSessionRequest request) {
        return ApiResponse.ok("Session cancelled", sessionService.cancel(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<SessionResponse> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return ApiResponse.ok("Session status updated", sessionService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sessionService.softDelete(id);
        return ApiResponse.ok("Session deleted", null);
    }

    @GetMapping("/{id}/attendance")
    public ApiResponse<List<SessionAttendanceSummary>> getAttendance(@PathVariable Long id) {
        return ApiResponse.ok(sessionService.getSessionAttendance(id));
    }
}
