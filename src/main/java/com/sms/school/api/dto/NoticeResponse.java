package com.sms.school.api.dto;

import com.sms.school.domain.Notice;

import java.time.Instant;

public record NoticeResponse(
        Long id,
        String title,
        String content,
        String targetAudience,
        String attachmentUrl,
        Instant publishedAt
) {
    public static NoticeResponse from(Notice n) {
        return new NoticeResponse(n.getId(), n.getTitle(), n.getContent(),
                n.getTargetAudience(), n.getAttachmentUrl(), n.getPublishedAt());
    }
}
