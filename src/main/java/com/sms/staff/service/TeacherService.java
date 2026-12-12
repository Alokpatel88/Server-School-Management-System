package com.sms.staff.service;

import com.sms.auth.UserInternalApi;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import com.sms.shared.tenant.TenantContext;
import com.sms.staff.api.dto.StaffDto.*;
import com.sms.staff.domain.Teacher;
import com.sms.staff.domain.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final UserInternalApi userInternalApi;

    @Transactional
    public TeacherResponse create(CreateTeacherRequest req) {
        if (teacherRepository.existsByEmployeeCodeIgnoreCase(req.employeeCode().trim())) {
            throw new BusinessException("DUPLICATE_EMPLOYEE_CODE",
                    "Teacher already exists with employee code: " + req.employeeCode(), HttpStatus.CONFLICT);
        }
        if (teacherRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new BusinessException("DUPLICATE_TEACHER_EMAIL",
                    "Teacher already exists with email: " + req.email(), HttpStatus.CONFLICT);
        }

        Long userId = null;
        if (req.createLogin()) {
            if (req.loginPassword() == null || req.loginPassword().isBlank()) {
                throw new BusinessException("PASSWORD_REQUIRED",
                        "loginPassword is required when createLogin=true", HttpStatus.BAD_REQUEST);
            }
            String role = (req.loginRole() != null && !req.loginRole().isBlank())
                    ? req.loginRole().trim().toUpperCase()
                    : "TEACHER";
            String fullName = (req.lastName() == null || req.lastName().isBlank())
                    ? req.firstName().trim()
                    : req.firstName().trim() + " " + req.lastName().trim();
            userId = userInternalApi.createTenantUser(
                    TenantContext.getCurrentTenant(), fullName, req.email(), req.loginPassword(), role
            );
        }

        Teacher saved = teacherRepository.save(Teacher.builder()
                .employeeCode(req.employeeCode().trim())
                .firstName(req.firstName().trim())
                .lastName(req.lastName())
                .email(req.email().trim().toLowerCase())
                .phone(req.phone())
                .gender(req.gender())
                .dateOfBirth(req.dateOfBirth())
                .qualification(req.qualification())
                .designation(req.designation() != null && !req.designation().isBlank() ? req.designation().trim() : "TEACHER")
                .department(req.department())
                .specialization(req.specialization())
                .joiningDate(req.joiningDate() != null ? req.joiningDate() : LocalDate.now())
                .baseSalary(req.baseSalary() != null ? req.baseSalary() : BigDecimal.ZERO)
                .bankAccountNo(req.bankAccountNo())
                .ifscCode(req.ifscCode())
                .panNumber(req.panNumber())
                .address(req.address())
                .status("ACTIVE")
                .userId(userId)
                .build());

        return TeacherResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<TeacherResponse> list(String status, Pageable pageable) {
        Page<Teacher> page = (status != null && !status.isBlank())
                ? teacherRepository.findByStatus(status.trim().toUpperCase(), pageable)
                : teacherRepository.findAll(pageable);
        return PageResponse.from(page.map(TeacherResponse::from));
    }

    @Transactional(readOnly = true)
    public TeacherResponse getById(Long id) {
        return TeacherResponse.from(findOrThrow(id));
    }

    @Transactional
    public TeacherResponse update(Long id, UpdateTeacherRequest req) {
        Teacher t = findOrThrow(id);
        t.setFirstName(req.firstName().trim());
        t.setLastName(req.lastName());
        t.setPhone(req.phone());
        t.setGender(req.gender());
        t.setDateOfBirth(req.dateOfBirth());
        t.setQualification(req.qualification());
        if (req.designation() != null) t.setDesignation(req.designation().trim());
        t.setDepartment(req.department());
        t.setSpecialization(req.specialization());
        if (req.baseSalary() != null) t.setBaseSalary(req.baseSalary());
        t.setBankAccountNo(req.bankAccountNo());
        t.setIfscCode(req.ifscCode());
        t.setPanNumber(req.panNumber());
        t.setAddress(req.address());
        if (req.status() != null && !req.status().isBlank()) {
            t.setStatus(req.status().trim().toUpperCase());
        }
        return TeacherResponse.from(teacherRepository.save(t));
    }

    @Transactional
    public TeacherResponse updateStatus(Long id, String status) {
        Teacher t = findOrThrow(id);
        String next = status.trim().toUpperCase();
        t.setStatus(next);
        if ("INACTIVE".equals(next) || "LEFT".equals(next)) {
            t.setLeavingDate(LocalDate.now());
            if (t.getUserId() != null) userInternalApi.setUserEnabled(t.getUserId(), false);
        } else if ("ACTIVE".equals(next)) {
            t.setLeavingDate(null);
            if (t.getUserId() != null) userInternalApi.setUserEnabled(t.getUserId(), true);
        }
        return TeacherResponse.from(teacherRepository.save(t));
    }

    private Teacher findOrThrow(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
    }

    @Transactional
    public void delete(Long id) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
        teacherRepository.delete(teacher);
    }
}
