package com.sms.student.service;

import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.storage.StorageService;
import com.sms.shared.tenant.TenantContext;
import com.sms.student.api.dto.StudentProfileDto.DocumentResponse;
import com.sms.student.api.dto.StudentResponse;
import com.sms.student.domain.Student;
import com.sms.student.domain.StudentDocument;
import com.sms.student.domain.StudentDocumentRepository;
import com.sms.student.domain.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * Handles validated student photo and document uploads/downloads via configurable StorageService.
 * Enforces MIME type allowlists, max file sizes, and tenant-scoped storage paths.
 */
@Service
@RequiredArgsConstructor
public class StudentFileService {

    private static final long MAX_PHOTO_BYTES = 2L * 1024 * 1024; // 2 MB
    private static final long MAX_DOC_BYTES = 5L * 1024 * 1024;   // 5 MB
    private static final Set<String> ALLOWED_PHOTO_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Set<String> ALLOWED_DOC_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    private final StudentRepository studentRepository;
    private final StudentDocumentRepository documentRepository;
    private final StorageService storageService;
    private final StudentActivityService activityService;

    public record FileDownload(Resource resource, String contentType, String fileName) {}

    @Transactional
    public StudentResponse uploadPhoto(Long studentId, MultipartFile file) {
        validateFile(file, ALLOWED_PHOTO_TYPES, MAX_PHOTO_BYTES, "Photo must be JPEG, PNG, or WEBP up to 2MB.");
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));

        String oldKey = student.getPhotoStorageKey();
        String newKey = storeMultipart(studentId, "photos", file);
        student.setPhotoStorageKey(newKey);
        student.setPhotoContentType(file.getContentType());
        Student saved = studentRepository.save(student);

        if (oldKey != null && !oldKey.isBlank()) {
            storageService.delete(oldKey);
        }
        activityService.record(studentId, "PHOTO_UPDATED", "Updated student profile photo (" + file.getOriginalFilename() + ")");
        return StudentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public FileDownload downloadPhoto(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        if (student.getPhotoStorageKey() == null || student.getPhotoStorageKey().isBlank()) {
            throw new ResourceNotFoundException("StudentPhoto", studentId);
        }
        Resource res = storageService.loadAsResource(student.getPhotoStorageKey());
        String ct = student.getPhotoContentType() != null ? student.getPhotoContentType() : "image/jpeg";
        return new FileDownload(res, ct, "student_" + studentId + "_photo");
    }

    @Transactional
    public DocumentResponse uploadDocument(Long studentId, String docType, String title, MultipartFile file) {
        validateFile(file, ALLOWED_DOC_TYPES, MAX_DOC_BYTES, "Document must be PDF, JPEG, or PNG up to 5MB.");
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", studentId);
        }
        String storageKey = storeMultipart(studentId, "documents", file);
        StudentDocument saved = documentRepository.save(StudentDocument.builder()
                .studentId(studentId)
                .docType(docType != null && !docType.isBlank() ? docType.trim().toUpperCase() : "OTHER")
                .title(title != null && !title.isBlank() ? title.trim() : file.getOriginalFilename())
                .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document")
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .storageKey(storageKey)
                .build());
        activityService.record(studentId, "DOCUMENT_UPLOADED", "Uploaded " + saved.getDocType() + ": " + saved.getTitle());
        return DocumentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listDocuments(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", studentId);
        }
        return documentRepository.findByStudentIdOrderByCreatedAtDesc(studentId)
                .stream().map(DocumentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public FileDownload downloadDocument(Long studentId, Long docId) {
        StudentDocument doc = documentRepository.findByIdAndStudentId(docId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentDocument", docId));
        Resource res = storageService.loadAsResource(doc.getStorageKey());
        return new FileDownload(res, doc.getContentType(), doc.getFileName());
    }

    @Transactional
    public void deleteDocument(Long studentId, Long docId) {
        StudentDocument doc = documentRepository.findByIdAndStudentId(docId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentDocument", docId));
        documentRepository.delete(doc);
        storageService.delete(doc.getStorageKey());
        activityService.record(studentId, "DOCUMENT_DELETED", "Deleted document: " + doc.getTitle());
    }

    private String storeMultipart(Long studentId, String subFolder, MultipartFile file) {
        try {
            String schoolCode = TenantContext.getCurrentTenant();
            return storageService.store(schoolCode, "students/" + studentId + "/" + subFolder,
                    file.getOriginalFilename(), file.getInputStream());
        } catch (IOException e) {
            throw new BusinessException("FILE_UPLOAD_FAILED", "Failed to read uploaded file", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void validateFile(MultipartFile file, Set<String> allowedTypes, long maxBytes, String message) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("EMPTY_FILE", "Uploaded file cannot be empty.", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessException("FILE_TOO_LARGE", message, HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String ct = file.getContentType();
        if (ct == null || !allowedTypes.contains(ct.toLowerCase())) {
            throw new BusinessException("INVALID_FILE_TYPE", message, HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
    }
}
