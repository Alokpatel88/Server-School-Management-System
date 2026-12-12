package com.sms.school.api;

import com.sms.school.api.dto.CreateNoticeRequest;
import com.sms.school.api.dto.NoticeResponse;
import com.sms.school.service.NoticeService;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<NoticeResponse> create(@Valid @RequestBody CreateNoticeRequest request) {
        return ApiResponse.ok("Notice published", noticeService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<NoticeResponse> update(@PathVariable Long id, @Valid @RequestBody CreateNoticeRequest request) {
        return ApiResponse.ok("Notice updated", noticeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return ApiResponse.ok("Notice deleted", null);
    }

    @GetMapping
    public ApiResponse<PageResponse<NoticeResponse>> list(Pageable pageable) {
        return ApiResponse.ok(noticeService.list(pageable));
    }
}
