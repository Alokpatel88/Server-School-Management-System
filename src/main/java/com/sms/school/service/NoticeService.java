package com.sms.school.service;

import com.sms.school.NoticeInternalApi;
import com.sms.school.NoticeSummary;
import com.sms.school.api.dto.CreateNoticeRequest;
import com.sms.school.api.dto.NoticeResponse;
import com.sms.school.domain.Notice;
import com.sms.school.domain.NoticeRepository;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService implements NoticeInternalApi {

    private final NoticeRepository noticeRepository;

    @Transactional
    public NoticeResponse create(CreateNoticeRequest request) {
        Notice saved = noticeRepository.save(Notice.builder()
                .title(request.title().trim())
                .content(request.content().trim())
                .targetAudience(request.targetAudience() != null ? request.targetAudience().trim().toUpperCase() : "ALL")
                .attachmentUrl(request.attachmentUrl())
                .publishedAt(Instant.now())
                .build());
        return NoticeResponse.from(saved);
    }

    @Transactional
    public NoticeResponse update(Long id, CreateNoticeRequest request) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notice", id));
        notice.setTitle(request.title().trim());
        notice.setContent(request.content().trim());
        if (request.targetAudience() != null) {
            notice.setTargetAudience(request.targetAudience().trim().toUpperCase());
        }
        notice.setAttachmentUrl(request.attachmentUrl());
        return NoticeResponse.from(noticeRepository.save(notice));
    }

    @Transactional
    public void delete(Long id) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notice", id));
        noticeRepository.delete(notice);
    }

    @Transactional(readOnly = true)
    public PageResponse<NoticeResponse> list(Pageable pageable) {
        return PageResponse.from(noticeRepository.findAll(pageable).map(NoticeResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoticeSummary> getLatestNotices(int limit) {
        return noticeRepository.findAll(PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "publishedAt")))
                .stream()
                .map(n -> new NoticeSummary(n.getId(), n.getTitle(), n.getTargetAudience(), n.getPublishedAt()))
                .toList();
    }
}
