package com.sms.student.service;

import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.student.api.dto.SchoolClassRequest;
import com.sms.student.api.dto.SchoolClassResponse;
import com.sms.student.domain.SchoolClass;
import com.sms.student.domain.SchoolClassRepository;
import com.sms.student.domain.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SchoolClassService {

    private final SchoolClassRepository classRepository;
    private final StudentRepository studentRepository;

    @Transactional
    public SchoolClassResponse create(SchoolClassRequest req) {
        String code = req.classCode().trim();
        String sec = (req.section() != null && !req.section().isBlank()) ? req.section().trim().toUpperCase() : "A";
        if (classRepository.existsByClassCodeIgnoreCaseAndSectionIgnoreCase(code, sec)) {
            throw new BusinessException("CLASS_ALREADY_EXISTS",
                    "Class " + code + "-" + sec + " already exists", HttpStatus.CONFLICT);
        }
        SchoolClass saved = classRepository.save(SchoolClass.builder()
                .classCode(code)
                .displayName(req.displayName().trim())
                .section(sec)
                .classTeacherId(req.classTeacherId())
                .roomNumber(req.roomNumber())
                .maxCapacity(req.maxCapacity() != null ? req.maxCapacity() : 40)
                .academicYearId(req.academicYearId())
                .active(true)
                .build());
        return toResponse(saved);
    }

    /** Seeds Class 1 to Class 12 (Section A) in one click without duplicating existing ones */
    @Transactional
    public List<SchoolClassResponse> seedDefaultClasses(int fromClass, int toClass, Long academicYearId) {
        List<SchoolClassResponse> created = new ArrayList<>();
        for (int i = fromClass; i <= toClass; i++) {
            String code = String.valueOf(i);
            if (!classRepository.existsByClassCodeIgnoreCaseAndSectionIgnoreCase(code, "A")) {
                SchoolClass saved = classRepository.save(SchoolClass.builder()
                        .classCode(code)
                        .displayName("Class " + i)
                        .section("A")
                        .maxCapacity(40)
                        .academicYearId(academicYearId)
                        .active(true)
                        .build());
                created.add(toResponse(saved));
            }
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<SchoolClassResponse> listAll() {
        return classRepository.findAllByOrderByClassCodeAscSectionAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SchoolClassResponse update(Long id, SchoolClassRequest req) {
        SchoolClass c = classRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SchoolClass", id));
        c.setDisplayName(req.displayName().trim());
        if (req.section() != null && !req.section().isBlank()) {
            c.setSection(req.section().trim().toUpperCase());
        }
        c.setClassTeacherId(req.classTeacherId());
        c.setRoomNumber(req.roomNumber());
        if (req.maxCapacity() != null) c.setMaxCapacity(req.maxCapacity());
        c.setAcademicYearId(req.academicYearId());
        return toResponse(classRepository.save(c));
    }

    @Transactional
    public SchoolClassResponse setActive(Long id, boolean active) {
        SchoolClass c = classRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SchoolClass", id));
        c.setActive(active);
        return toResponse(classRepository.save(c));
    }

    private SchoolClassResponse toResponse(SchoolClass c) {
        long count = studentRepository.countByClassIdIgnoreCaseAndSectionIgnoreCaseAndStatus(
                c.getClassCode(), c.getSection(), "ACTIVE");
        return SchoolClassResponse.from(c, count);
    }

    @Transactional
    public List<SchoolClassResponse> seedSelectedClasses(List<String> classCodes, String section, Long academicYearId) {
        String sec = (section == null || section.isBlank()) ? "A" : section.trim().toUpperCase();
        List<SchoolClassResponse> created = new java.util.ArrayList<>();
        if (classCodes == null) return created;
        for (String raw : classCodes) {
            if (raw == null || raw.isBlank()) continue;
            String code = raw.trim();
            if (!classRepository.existsByClassCodeIgnoreCaseAndSectionIgnoreCase(code, sec)) {
                String label = code.matches("\\d+") ? "Class " + code : code;
                SchoolClass sc = SchoolClass.builder()
                        .classCode(code)
                        .displayName(label)
                        .section(sec)
                        .maxCapacity(40)
                        .academicYearId(academicYearId)
                        .active(true)
                        .build();
                created.add(toResponse(classRepository.save(sc)));
            }
        }
        return created;
    }

    @Transactional
    public void delete(Long id) {
        SchoolClass sc = classRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SchoolClass", id));
        classRepository.delete(sc);
    }
}
