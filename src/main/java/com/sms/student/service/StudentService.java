package com.sms.student.service;

import com.sms.auth.UserInternalApi;
import com.sms.school.NoticeInternalApi;
import com.sms.school.NoticeSummary;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import com.sms.shared.tenant.TenantContext;
import com.sms.student.FeeSummaryRequest;
import com.sms.student.StudentEnrolledEvent;
import com.sms.student.StudentInternalApi;
import com.sms.student.StudentSummary;
import com.sms.student.api.dto.*;
import com.sms.student.domain.Student;
import com.sms.student.domain.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentService implements StudentInternalApi {

    private final StudentRepository studentRepository;
    private final NoticeInternalApi noticeInternalApi;
    private final UserInternalApi userInternalApi;
    private final StudentActivityService activityService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public StudentResponse enrollStudent(CreateStudentRequest request) {
        if (studentRepository.existsByAdmissionNoIgnoreCase(request.admissionNo().trim())) {
            throw new BusinessException("DUPLICATE_ADMISSION_NO",
                    "Student already exists with admission number: " + request.admissionNo(), HttpStatus.CONFLICT);
        }

        Long linkedUserId = null;
        if (request.studentLoginEmail() != null && !request.studentLoginEmail().isBlank()
                && request.studentLoginPassword() != null && !request.studentLoginPassword().isBlank()) {
            String fullName = (request.lastName() == null || request.lastName().isBlank())
                    ? request.firstName().trim()
                    : request.firstName().trim() + " " + request.lastName().trim();
            linkedUserId = userInternalApi.createTenantUser(
                    TenantContext.getCurrentTenant(), fullName,
                    request.studentLoginEmail(), request.studentLoginPassword(), "STUDENT"
            );
        }

        Student saved = studentRepository.save(Student.builder()
                .admissionNo(request.admissionNo().trim())
                .rollNumber(request.rollNumber())
                .firstName(request.firstName().trim())
                .lastName(request.lastName())
                .gender(request.gender())
                .dateOfBirth(request.dateOfBirth())
                .bloodGroup(request.bloodGroup())
                .category(request.category())
                .aadhaarLast4(request.aadhaarLast4())
                .classId(request.classId().trim())
                .section(request.section())
                .batchName(request.batchName())
                .fatherName(request.fatherName())
                .motherName(request.motherName())
                .parentName(request.parentName() != null ? request.parentName() : request.fatherName())
                .parentPhone(request.parentPhone())
                .parentEmail(request.parentEmail())
                .emergencyContact(request.emergencyContact())
                .address(request.address())
                .city(request.city())
                .state(request.state())
                .pincode(request.pincode())
                .admissionDate(request.admissionDate() != null ? request.admissionDate() : LocalDate.now())
                .userId(linkedUserId)
                .status("ACTIVE")
                .totalFeeDue(BigDecimal.ZERO)
                .build());

        activityService.record(saved.getId(), "ENROLLED",
                "Enrolled in Class " + saved.getClassId() + (saved.getSection() != null ? "-" + saved.getSection() : ""));

        eventPublisher.publishEvent(new StudentEnrolledEvent(
                TenantContext.getCurrentTenant(),
                saved.getId(),
                saved.getClassId(),
                request.academicYearId(),
                Instant.now()
        ));

        return StudentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public StudentResponse getById(Long id) {
        return StudentResponse.from(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentResponse> list(String classId, String batchName, String status, String search, Pageable pageable) {
        String cls = (classId != null && !classId.isBlank()) ? classId.trim() : null;
        String batch = (batchName != null && !batchName.isBlank()) ? batchName.trim() : null;
        String st = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : null;
        String q = (search != null && !search.isBlank()) ? search.trim() : null;
        Specification<Student> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cls != null) {
                predicates.add(cb.equal(cb.lower(root.get("classId")), cls.toLowerCase()));
            }
            if (batch != null) {
                predicates.add(cb.equal(cb.lower(root.get("batchName")), batch.toLowerCase()));
            }
            if (st != null) {
                predicates.add(cb.equal(cb.upper(root.get("status")), st.toUpperCase()));
            }
            if (q != null) {
                String pattern = "%" + q.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("admissionNo")), pattern),
                        cb.like(cb.lower(root.get("firstName")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("lastName"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("parentPhone"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Student> page = studentRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(StudentResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentResponse> listByClass(String classCode, String section, String status, Pageable pageable) {
        String cls = classCode.trim();
        Page<Student> page;
        if (section != null && !section.isBlank()) {
            page = (status != null && !status.isBlank())
                    ? studentRepository.findByClassIdIgnoreCaseAndSectionIgnoreCaseAndStatus(cls, section.trim(), status.trim().toUpperCase(), pageable)
                    : studentRepository.findByClassIdIgnoreCaseAndSectionIgnoreCase(cls, section.trim(), pageable);
        } else {
            page = (status != null && !status.isBlank())
                    ? studentRepository.findByClassIdIgnoreCaseAndStatus(cls, status.trim().toUpperCase(), pageable)
                    : studentRepository.findByClassIdIgnoreCase(cls, pageable);
        }
        return PageResponse.from(page.map(StudentResponse::from));
    }

    @Transactional
    public StudentResponse update(Long id, UpdateStudentRequest request) {
        Student s = findOrThrow(id);
        s.setFirstName(request.firstName().trim());
        s.setLastName(request.lastName());
        s.setClassId(request.classId().trim());
        s.setSection(request.section());
        s.setBatchName(request.batchName());
        s.setRollNumber(request.rollNumber());
        s.setGender(request.gender());
        s.setDateOfBirth(request.dateOfBirth());
        s.setBloodGroup(request.bloodGroup());
        s.setCategory(request.category());
        s.setAadhaarLast4(request.aadhaarLast4());
        s.setFatherName(request.fatherName());
        s.setMotherName(request.motherName());
        s.setParentName(request.parentName());
        s.setParentPhone(request.parentPhone());
        s.setParentEmail(request.parentEmail());
        s.setEmergencyContact(request.emergencyContact());
        s.setAddress(request.address());
        s.setCity(request.city());
        s.setState(request.state());
        s.setPincode(request.pincode());
        s.setStatus(request.status().trim().toUpperCase());
        Student saved = studentRepository.save(s);
        activityService.record(id, "PROFILE_UPDATED", "Updated student profile (Class " + saved.getClassId() + ", Status " + saved.getStatus() + ")");
        return StudentResponse.from(saved);
    }

    @Transactional
    public StudentResponse deactivate(Long id, DeactivateStudentRequest request) {
        Student s = findOrThrow(id);
        String nextStatus = (request != null && request.status() != null && !request.status().isBlank())
                ? request.status().trim().toUpperCase()
                : "LEFT";
        s.setStatus(nextStatus);
        s.setLeavingDate(request != null && request.leavingDate() != null ? request.leavingDate() : LocalDate.now());
        if (request != null) {
            s.setLeavingReason(request.leavingReason());
            s.setTcNumber(request.tcNumber());
        }
        if (s.getUserId() != null) {
            userInternalApi.setUserEnabled(s.getUserId(), false);
        }
        Student saved = studentRepository.save(s);
        activityService.record(id, "DEACTIVATED", "Marked " + nextStatus + (s.getTcNumber() != null ? " (TC: " + s.getTcNumber() + ")" : ""));
        return StudentResponse.from(saved);
    }

    @Transactional
    public StudentResponse reactivate(Long id, String newClassId, String newSection) {
        Student s = findOrThrow(id);
        s.setStatus("ACTIVE");
        s.setLeavingDate(null);
        if (newClassId != null && !newClassId.isBlank()) s.setClassId(newClassId.trim());
        if (newSection != null && !newSection.isBlank()) s.setSection(newSection.trim());
        if (s.getUserId() != null) {
            userInternalApi.setUserEnabled(s.getUserId(), true);
        }
        Student saved = studentRepository.save(s);
        activityService.record(id, "REACTIVATED", "Reactivated in Class " + saved.getClassId());
        return StudentResponse.from(saved);
    }

    @Transactional
    public void softDelete(Long id) {
        Student student = findOrThrow(id);
        if (student.getUserId() != null) {
            userInternalApi.setUserEnabled(student.getUserId(), false);
        }
        activityService.record(id, "SOFT_DELETED", "Student record soft-deleted");
        studentRepository.delete(student);
    }

    @Transactional(readOnly = true)
    public StudentOverviewResponse getOverview(Long id) {
        Student student = findOrThrow(id);
        List<NoticeSummary> notices = noticeInternalApi.getLatestNotices(5);
        return new StudentOverviewResponse(StudentResponse.from(student), student.getTotalFeeDue(), notices);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentSummary getStudentSummary(Long studentId) {
        Student s = findOrThrow(studentId);
        return new StudentSummary(
                s.getId(), s.getAdmissionNo(), s.getFullName(),
                s.getClassId(), s.getSection(), s.getTotalFeeDue(), s.getStatus()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentSummary> getStudentsByClass(String classCode) {
        return studentRepository.findByClassIdIgnoreCaseAndStatusOrderByRollNumberAscFirstNameAsc(classCode.trim(), "ACTIVE")
                .stream()
                .map(s -> new StudentSummary(
                        s.getId(), s.getAdmissionNo(), s.getFullName(),
                        s.getClassId(), s.getSection(), s.getTotalFeeDue(), s.getStatus()))
                .toList();
    }

    @Override
    @Transactional
    public void updateFeeSummary(Long studentId, FeeSummaryRequest request) {
        Student student = findOrThrow(studentId);
        student.setTotalFeeDue(request.totalFeeDue() != null ? request.totalFeeDue() : BigDecimal.ZERO);
        studentRepository.save(student);
    }

    private Student findOrThrow(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student", id));
    }
    
    public List<StudentResponse> listAllIncludingDeleted() {
		List<Student> students = studentRepository.findAllIncludingDeleted();
		return students.stream().map(StudentResponse::from).toList();
	}
}
