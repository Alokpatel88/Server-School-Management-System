package com.sms.school.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateNoticeRequest(
        @NotBlank String title,
        @NotBlank String content,
        String targetAudience,
        String attachmentUrl
) {
}
