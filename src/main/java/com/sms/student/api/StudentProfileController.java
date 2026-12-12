package com.sms.student.api;

import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import com.sms.student.api.dto.StudentProfileDto.*;
import com.sms.student.api.dto.StudentResponse;
import com.sms.student.service.StudentActivityService;
import com.sms.student.service.StudentContactService;
import com.sms.student.service.StudentFileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Manages Student Profile Photos, Document Vault, Multiple Parent Contacts (with consent),
 * and Student Activity History. All file downloads are authenticated and tenant-isolated.
 */
@RestController
@RequestMapping("/api/v1/students/{studentId}")
@RequiredArgsConstructor
public class StudentProfileController {

    private final StudentFileService fileService;
    private final StudentContactService contactService;
    private final StudentActivityService activityService;

    // --- Profile Photo ---
    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<StudentResponse> uploadPhoto(
            @PathVariable Long studentId,
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("Student photo uploaded", fileService.uploadPhoto(studentId, file));
    }

    @GetMapping("/photo")
    public ResponseEntity<Resource> downloadPhoto(@PathVariable Long studentId) {
        StudentFileService.FileDownload dl = fileService.downloadPhoto(studentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dl.contentType()))
                .body(dl.resource());
    }

    // --- Documents ---
    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<DocumentResponse> uploadDocument(
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "OTHER") String docType,
            @RequestParam(required = false) String title,
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("Document uploaded", fileService.uploadDocument(studentId, docType, title, file));
    }

    @GetMapping("/documents")
    public ApiResponse<List<DocumentResponse>> listDocuments(@PathVariable Long studentId) {
        return ApiResponse.ok(fileService.listDocuments(studentId));
    }

    @GetMapping("/documents/{docId}/download")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long studentId, @PathVariable Long docId) {
        StudentFileService.FileDownload dl = fileService.downloadDocument(studentId, docId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dl.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dl.fileName() + "\"")
                .body(dl.resource());
    }

    @DeleteMapping("/documents/{docId}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> deleteDocument(@PathVariable Long studentId, @PathVariable Long docId) {
        fileService.deleteDocument(studentId, docId);
        return ApiResponse.ok("Document deleted", null);
    }

    // --- Multiple Parent / Guardian Contacts ---
    @PostMapping("/contacts")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<ContactResponse> addContact(
            @PathVariable Long studentId,
            @Valid @RequestBody ContactRequest request) {
        return ApiResponse.ok("Contact added", contactService.addContact(studentId, request));
    }

    @PutMapping("/contacts/{contactId}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<ContactResponse> updateContact(
            @PathVariable Long studentId,
            @PathVariable Long contactId,
            @Valid @RequestBody ContactRequest request) {
        return ApiResponse.ok("Contact updated", contactService.updateContact(studentId, contactId, request));
    }

    @GetMapping("/contacts")
    public ApiResponse<List<ContactResponse>> listContacts(@PathVariable Long studentId) {
        return ApiResponse.ok(contactService.listContacts(studentId));
    }

    @DeleteMapping("/contacts/{contactId}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> deleteContact(@PathVariable Long studentId, @PathVariable Long contactId) {
        contactService.deleteContact(studentId, contactId);
        return ApiResponse.ok("Contact deleted", null);
    }

    // --- Activity Timeline ---
    @GetMapping("/activity")
    public ApiResponse<PageResponse<ActivityResponse>> getActivityHistory(
            @PathVariable Long studentId,
            Pageable pageable) {
        return ApiResponse.ok(activityService.getHistory(studentId, pageable));
    }
}
