package com.sms.student.service;

import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.student.StudentContactInternalApi;
import com.sms.student.StudentContactSummary;
import com.sms.student.api.dto.StudentProfileDto.ContactRequest;
import com.sms.student.api.dto.StudentProfileDto.ContactResponse;
import com.sms.student.domain.Student;
import com.sms.student.domain.StudentContact;
import com.sms.student.domain.StudentContactRepository;
import com.sms.student.domain.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class StudentContactService implements StudentContactInternalApi {

    private final StudentContactRepository contactRepository;
    private final StudentRepository studentRepository;
    private final StudentActivityService activityService;

    @Transactional
    public ContactResponse addContact(Long studentId, ContactRequest req) {
        ensureStudentExists(studentId);
        if (req.primaryContact()) {
            clearExistingPrimary(studentId);
        }
        StudentContact saved = contactRepository.save(StudentContact.builder()
                .studentId(studentId)
                .relation(req.relation().trim().toUpperCase())
                .name(req.name().trim())
                .phone(req.phone().trim())
                .whatsappNumber(req.whatsappNumber() != null ? req.whatsappNumber().trim() : req.phone().trim())
                .email(req.email())
                .primaryContact(req.primaryContact())
                .whatsappConsent(req.whatsappConsent() == null || req.whatsappConsent())
                .smsConsent(req.smsConsent() == null || req.smsConsent())
                .emailConsent(req.emailConsent() == null || req.emailConsent())
                .build());
        activityService.record(studentId, "CONTACT_ADDED", "Added " + saved.getRelation() + " contact: " + saved.getName());
        return ContactResponse.from(saved);
    }

    @Transactional
    public ContactResponse updateContact(Long studentId, Long contactId, ContactRequest req) {
        StudentContact c = contactRepository.findByIdAndStudentId(contactId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentContact", contactId));
        if (req.primaryContact() && !c.isPrimaryContact()) {
            clearExistingPrimary(studentId);
        }
        c.setRelation(req.relation().trim().toUpperCase());
        c.setName(req.name().trim());
        c.setPhone(req.phone().trim());
        c.setWhatsappNumber(req.whatsappNumber() != null ? req.whatsappNumber().trim() : req.phone().trim());
        c.setEmail(req.email());
        c.setPrimaryContact(req.primaryContact());
        if (req.whatsappConsent() != null) c.setWhatsappConsent(req.whatsappConsent());
        if (req.smsConsent() != null) c.setSmsConsent(req.smsConsent());
        if (req.emailConsent() != null) c.setEmailConsent(req.emailConsent());
        StudentContact saved = contactRepository.save(c);
        activityService.record(studentId, "CONTACT_UPDATED", "Updated contact: " + saved.getName());
        return ContactResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> listContacts(Long studentId) {
        ensureStudentExists(studentId);
        return contactRepository.findByStudentIdOrderByPrimaryContactDescIdAsc(studentId)
                .stream().map(ContactResponse::from).toList();
    }

    @Transactional
    public void deleteContact(Long studentId, Long contactId) {
        StudentContact c = contactRepository.findByIdAndStudentId(contactId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentContact", contactId));
        contactRepository.delete(c);
        activityService.record(studentId, "CONTACT_REMOVED", "Removed contact: " + c.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StudentContactSummary> getPrimaryContact(Long studentId) {
        Student student = studentRepository.findById(studentId).orElse(null);
        if (student == null) return Optional.empty();

        Optional<StudentContact> primary = contactRepository.findFirstByStudentIdAndPrimaryContactTrue(studentId);
        if (primary.isPresent()) {
            StudentContact c = primary.get();
            return Optional.of(new StudentContactSummary(
                    studentId, student.getFullName(), c.getRelation(), c.getName(),
                    c.getPhone(), c.getWhatsappNumber(), c.getEmail(),
                    c.isWhatsappConsent(), c.isSmsConsent(), c.isEmailConsent()
            ));
        }

        // Fallback to legacy parent fields on Student entity if no StudentContact row exists yet
        if (student.getParentPhone() != null && !student.getParentPhone().isBlank()) {
            return Optional.of(new StudentContactSummary(
                    studentId, student.getFullName(), "GUARDIAN",
                    student.getParentName() != null ? student.getParentName() : "Parent",
                    student.getParentPhone(), student.getParentPhone(), student.getParentEmail(),
                    true, true, true
            ));
        }
        return Optional.empty();
    }

    private void clearExistingPrimary(Long studentId) {
        contactRepository.findFirstByStudentIdAndPrimaryContactTrue(studentId).ifPresent(existing -> {
            existing.setPrimaryContact(false);
            contactRepository.save(existing);
        });
    }

    private void ensureStudentExists(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", studentId);
        }
    }
}
