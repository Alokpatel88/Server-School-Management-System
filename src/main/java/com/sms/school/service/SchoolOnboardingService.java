package com.sms.school.service;

import com.sms.auth.UserInternalApi;
import com.sms.school.SchoolOnboardedEvent;
import com.sms.school.api.dto.OnboardSchoolRequest;
import com.sms.school.api.dto.SchoolResponse;
import com.sms.school.api.dto.UpdateSchoolRequest;
import com.sms.school.domain.AcademicYear;
import com.sms.school.domain.AcademicYearRepository;
import com.sms.school.domain.School;
import com.sms.school.domain.SchoolRepository;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import com.sms.shared.tenant.TenantContext;
import com.sms.shared.tenant.TenantExecutor;
import com.sms.shared.tenant.TenantSchemaManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SchoolOnboardingService {

    private final SchoolRepository schoolRepository;
    private final AcademicYearRepository academicYearRepository;
    private final TenantSchemaManager tenantSchemaManager;
    private final TenantExecutor tenantExecutor;
    private final UserInternalApi userInternalApi;
    private final ApplicationEventPublisher eventPublisher;

    public SchoolResponse onboardSchool(OnboardSchoolRequest request) {
        String code = request.schoolCode().trim().toLowerCase();
        if (!TenantContext.isValidSchoolCode(code)) {
            throw new BusinessException("INVALID_SCHOOL_CODE", "Invalid school code format", HttpStatus.BAD_REQUEST);
        }
        if (schoolRepository.existsBySchoolCodeIgnoreCase(code)) {
            throw new BusinessException("SCHOOL_ALREADY_EXISTS", "School code already exists: " + code, HttpStatus.CONFLICT);
        }

        School savedSchool = schoolRepository.save(School.builder()
                .schoolCode(code)
                .name(request.name().trim())
                .email(request.email())
                .phone(request.phone())
                .address(request.address())
                .status("ACTIVE")
                .build());

        boolean schemaCreated = false;
        try {
            tenantSchemaManager.createAndMigrateTenant(code);
            schemaCreated = true;

            userInternalApi.createSchoolAdmin(code, request.adminUsername(), request.adminEmail(), request.adminPassword());

            tenantExecutor.runAs(code, this::seedDefaultAcademicYear);

            eventPublisher.publishEvent(new SchoolOnboardedEvent(
                    savedSchool.getId(), code, savedSchool.getName(), request.adminEmail(), Instant.now()
            ));

            log.info("School '{}' (code={}) onboarded successfully.", savedSchool.getName(), code);
            return SchoolResponse.from(savedSchool);
        } catch (Exception ex) {
            log.error("School onboarding failed for code={}. Running compensation cleanup.", code, ex);
            if (schemaCreated) {
                tenantSchemaManager.dropSchemaQuietly(code);
            }
            schoolRepository.deleteById(savedSchool.getId());
            if (ex instanceof BusinessException be) throw be;
            throw new BusinessException("ONBOARDING_FAILED", "Failed to onboard school: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<SchoolResponse> listSchools(Pageable pageable) {
        return PageResponse.from(schoolRepository.findAll(pageable).map(SchoolResponse::from));
    }

    @Transactional(readOnly = true)
    public SchoolResponse getById(Long id) {
        return SchoolResponse.from(schoolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("School", id)));
    }

    @Transactional
    public SchoolResponse updateSchool(Long id, UpdateSchoolRequest req) {
        School s = schoolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("School", id));
        s.setName(req.name().trim());
        if (req.board() != null) s.setBoard(req.board().trim().toUpperCase());
        s.setAffiliationNo(req.affiliationNo());
        s.setPrincipalName(req.principalName());
        s.setEmail(req.email());
        s.setPhone(req.phone());
        s.setWebsite(req.website());
        s.setAddress(req.address());
        s.setCity(req.city());
        s.setState(req.state());
        s.setPincode(req.pincode());
        if (req.subscriptionPlan() != null) s.setSubscriptionPlan(req.subscriptionPlan().trim().toUpperCase());
        return SchoolResponse.from(schoolRepository.save(s));
    }

    @Transactional
    public SchoolResponse updateStatus(Long id, String status) {
        School s = schoolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("School", id));
        String normalized = status.trim().toUpperCase();
        if (!normalized.equals("ACTIVE") && !normalized.equals("SUSPENDED")) {
            throw new BusinessException("INVALID_STATUS", "Status must be ACTIVE or SUSPENDED", HttpStatus.BAD_REQUEST);
        }
        s.setStatus(normalized);
        return SchoolResponse.from(schoolRepository.save(s));
    }

    private void seedDefaultAcademicYear() {
        int year = LocalDate.now().getYear();
        academicYearRepository.save(AcademicYear.builder()
                .name(year + "-" + (year + 1))
                .startDate(LocalDate.of(year, 4, 1))
                .endDate(LocalDate.of(year + 1, 3, 31))
                .active(true)
                .build());
    }
}
