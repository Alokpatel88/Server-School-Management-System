package com.sms.academic.service;

import com.sms.academic.api.dto.AcademicDto.*;
import com.sms.academic.domain.Exam;
import com.sms.academic.domain.ExamRepository;
import com.sms.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExamService {

    private final ExamRepository examRepository;

    @Transactional
    public ExamResponse create(ExamRequest req) {
        Exam saved = examRepository.save(Exam.builder()
                .academicYearId(req.academicYearId())
                .classCode(req.classCode().trim())
                .name(req.name().trim())
                .examType(req.examType().trim().toUpperCase())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .status(req.status() != null && !req.status().isBlank() ? req.status().trim().toUpperCase() : "SCHEDULED")
                .remarks(req.remarks())
                .build());
        return ExamResponse.from(saved);
    }

    @Transactional
    public ExamResponse update(Long id, ExamRequest req) {
        Exam e = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", id));
        e.setAcademicYearId(req.academicYearId());
        e.setClassCode(req.classCode().trim());
        e.setName(req.name().trim());
        e.setExamType(req.examType().trim().toUpperCase());
        e.setStartDate(req.startDate());
        e.setEndDate(req.endDate());
        if (req.status() != null && !req.status().isBlank()) {
            e.setStatus(req.status().trim().toUpperCase());
        }
        e.setRemarks(req.remarks());
        return ExamResponse.from(examRepository.save(e));
    }

    @Transactional
    public ExamResponse updateStatus(Long id, String status) {
        Exam e = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", id));
        e.setStatus(status.trim().toUpperCase());
        return ExamResponse.from(examRepository.save(e));
    }

    @Transactional(readOnly = true)
    public List<ExamResponse> list(Long academicYearId, String classCode) {
        List<Exam> list;
        if (academicYearId != null && classCode != null && !classCode.isBlank()) {
            list = examRepository.findByAcademicYearIdAndClassCodeIgnoreCaseOrderByStartDateAscIdAsc(academicYearId, classCode.trim());
        } else if (classCode != null && !classCode.isBlank()) {
            list = examRepository.findByClassCodeIgnoreCaseOrderByStartDateDescIdDesc(classCode.trim());
        } else if (academicYearId != null) {
            list = examRepository.findByAcademicYearIdOrderByStartDateAscIdAsc(academicYearId);
        } else {
            list = examRepository.findAll();
        }
        return list.stream().map(ExamResponse::from).toList();
    }

    @Transactional
    public void delete(Long id) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", id));
        examRepository.delete(exam);
    }
}
