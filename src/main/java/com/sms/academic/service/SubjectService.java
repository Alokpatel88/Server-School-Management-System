package com.sms.academic.service;

import com.sms.academic.api.dto.AcademicDto.*;
import com.sms.academic.domain.Subject;
import com.sms.academic.domain.SubjectRepository;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectRepository subjectRepository;

    @Transactional
    public SubjectResponse create(SubjectRequest req) {
        String cls = req.classCode().trim();
        String code = req.subjectCode().trim().toUpperCase();
        if (subjectRepository.existsByClassCodeIgnoreCaseAndSubjectCodeIgnoreCase(cls, code)) {
            throw new BusinessException("DUPLICATE_SUBJECT",
                    "Subject " + code + " already exists for Class " + cls, HttpStatus.CONFLICT);
        }
        Subject saved = subjectRepository.save(Subject.builder()
                .classCode(cls)
                .subjectCode(code)
                .name(req.name().trim())
                .subjectType(req.subjectType() != null ? req.subjectType().trim().toUpperCase() : "THEORY")
                .maxMarks(req.maxMarks() != null ? req.maxMarks() : new BigDecimal("100.00"))
                .passingMarks(req.passingMarks() != null ? req.passingMarks() : new BigDecimal("33.00"))
                .defaultSubject(false)
                .active(true)
                .build());
        return SubjectResponse.from(saved);
    }

    /**
     * One-click Default Subject Seeder for any class based on Indian CBSE/State curriculum.
     * - Class 1-5: English, Hindi, Mathematics, EVS, Computer, GK
     * - Class 6-8: English, Hindi, Mathematics, Science, Social Science, Computer, Sanskrit
     * - Class 9-12: English, Mathematics, Science, Social Science, Hindi, Computer Science
     */
    @Transactional
    public List<SubjectResponse> seedDefaultSubjectsForClass(String classCode) {
        String cls = classCode.trim();
        int numeric = parseClassNumber(cls);
        List<String[]> defaults;
        if (numeric >= 1 && numeric <= 5) {
            defaults = List.of(
                    new String[]{"ENG", "English"},
                    new String[]{"HIN", "Hindi"},
                    new String[]{"MATH", "Mathematics"},
                    new String[]{"EVS", "Environmental Studies"},
                    new String[]{"COMP", "Computer"},
                    new String[]{"GK", "General Knowledge"}
            );
        } else if (numeric >= 6 && numeric <= 8) {
            defaults = List.of(
                    new String[]{"ENG", "English"},
                    new String[]{"HIN", "Hindi"},
                    new String[]{"MATH", "Mathematics"},
                    new String[]{"SCI", "Science"},
                    new String[]{"SST", "Social Science"},
                    new String[]{"COMP", "Computer"},
                    new String[]{"SANS", "Sanskrit"}
            );
        } else {
            defaults = List.of(
                    new String[]{"ENG", "English"},
                    new String[]{"MATH", "Mathematics"},
                    new String[]{"SCI", "Science"},
                    new String[]{"SST", "Social Science"},
                    new String[]{"HIN", "Hindi"},
                    new String[]{"CS", "Computer Science"}
            );
        }

        List<SubjectResponse> created = new ArrayList<>();
        for (String[] item : defaults) {
            if (!subjectRepository.existsByClassCodeIgnoreCaseAndSubjectCodeIgnoreCase(cls, item[0])) {
                Subject saved = subjectRepository.save(Subject.builder()
                        .classCode(cls)
                        .subjectCode(item[0])
                        .name(item[1])
                        .subjectType("THEORY")
                        .maxMarks(new BigDecimal("100.00"))
                        .passingMarks(new BigDecimal("33.00"))
                        .defaultSubject(true)
                        .active(true)
                        .build());
                created.add(SubjectResponse.from(saved));
            }
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> listByClass(String classCode) {
        return subjectRepository.findByClassCodeIgnoreCaseOrderByNameAsc(classCode.trim())
                .stream().map(SubjectResponse::from).toList();
    }

    @Transactional
    public SubjectResponse update(Long id, SubjectRequest req) {
        Subject s = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", id));
        s.setName(req.name().trim());
        if (req.subjectType() != null) s.setSubjectType(req.subjectType().trim().toUpperCase());
        if (req.maxMarks() != null) s.setMaxMarks(req.maxMarks());
        if (req.passingMarks() != null) s.setPassingMarks(req.passingMarks());
        return SubjectResponse.from(subjectRepository.save(s));
    }

    @Transactional
    public void delete(Long id) {
        Subject s = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", id));
        subjectRepository.delete(s);
    }

    private int parseClassNumber(String classCode) {
        try {
            return Integer.parseInt(classCode.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException ex) {
            return 1;
        }
    }
}
