package com.sms.student.service;

import com.sms.shared.response.PageResponse;
import com.sms.student.api.dto.StudentProfileDto.ActivityResponse;
import com.sms.student.domain.StudentActivityLog;
import com.sms.student.domain.StudentActivityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class StudentActivityService {

    private final StudentActivityLogRepository repository;

    @Transactional
    public void record(Long studentId, String actionType, String description) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal()))
                ? auth.getName()
                : "SYSTEM";
        repository.save(StudentActivityLog.builder()
                .studentId(studentId)
                .actionType(actionType)
                .description(description)
                .performedBy(actor)
                .createdAt(Instant.now())
                .build());
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityResponse> getHistory(Long studentId, Pageable pageable) {
        return PageResponse.from(repository.findByStudentIdOrderByCreatedAtDesc(studentId, pageable)
                .map(ActivityResponse::from));
    }
}
