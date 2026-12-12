package com.sms.school.service;

import com.sms.school.api.dto.AcademicYearResponse;
import com.sms.school.api.dto.CreateAcademicYearRequest;
import com.sms.school.domain.AcademicYear;
import com.sms.school.domain.AcademicYearRepository;
import com.sms.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AcademicYearService {

    private final AcademicYearRepository repository;

    @Transactional
    public AcademicYearResponse create(CreateAcademicYearRequest request) {
        if (request.active()) {
            deactivateExisting();
        }
        AcademicYear saved = repository.save(AcademicYear.builder()
                .name(request.name().trim())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .active(request.active())
                .build());
        return AcademicYearResponse.from(saved);
    }

    @Transactional
    public AcademicYearResponse update(Long id, CreateAcademicYearRequest request) {
        AcademicYear ay = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", id));
        if (request.active() && !ay.isActive()) {
            deactivateExisting();
        }
        ay.setName(request.name().trim());
        ay.setStartDate(request.startDate());
        ay.setEndDate(request.endDate());
        ay.setActive(request.active());
        return AcademicYearResponse.from(repository.save(ay));
    }

    @Transactional(readOnly = true)
    public List<AcademicYearResponse> listAll() {
        return repository.findAll().stream().map(AcademicYearResponse::from).toList();
    }

    private void deactivateExisting() {
        repository.findByActiveTrue().ifPresent(existing -> {
            existing.setActive(false);
            repository.saveAndFlush(existing);
        });
    }

    @Transactional
    public void delete(Long id) {
        AcademicYear ay = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", id));
        repository.delete(ay);
    }
}
