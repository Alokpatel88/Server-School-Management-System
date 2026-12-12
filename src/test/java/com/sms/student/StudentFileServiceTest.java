package com.sms.student;

import com.sms.shared.exception.BusinessException;
import com.sms.shared.storage.StorageService;
import com.sms.shared.tenant.TenantContext;
import com.sms.student.api.dto.StudentResponse;
import com.sms.student.domain.Student;
import com.sms.student.domain.StudentDocumentRepository;
import com.sms.student.domain.StudentRepository;
import com.sms.student.service.StudentActivityService;
import com.sms.student.service.StudentFileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentFileServiceTest {

    @Mock private StudentRepository studentRepository;
    @Mock private StudentDocumentRepository documentRepository;
    @Mock private StorageService storageService;
    @Mock private StudentActivityService activityService;

    @InjectMocks private StudentFileService fileService;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void rejectsUnsupportedPhotoMimeType() {
        MockMultipartFile exe = new MockMultipartFile("file", "bad.exe", "application/octet-stream", new byte[]{1, 2, 3});
        assertThatThrownBy(() -> fileService.uploadPhoto(1L, exe))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("JPEG, PNG, or WEBP");
    }

    @Test
    void rejectsOversizedPhoto() {
        byte[] tooBig = new byte[(2 * 1024 * 1024) + 10];
        MockMultipartFile large = new MockMultipartFile("file", "huge.jpg", "image/jpeg", tooBig);
        assertThatThrownBy(() -> fileService.uploadPhoto(1L, large))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("2MB");
    }

    @Test
    void uploadsValidPhotoAndLogsActivity() {
        TenantContext.setTenant("dps_noida");
        Student student = Student.builder().id(10L).admissionNo("ADM-1").firstName("Aarav").classId("10").build();
        MockMultipartFile img = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{10, 20, 30});

        when(studentRepository.findById(10L)).thenReturn(Optional.of(student));
        when(storageService.store(eq("dps_noida"), eq("students/10/photos"), eq("photo.png"), any()))
                .thenReturn("dps_noida/students/10/photos/uuid_photo.png");
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        StudentResponse res = fileService.uploadPhoto(10L, img);

        assertThat(res.hasPhoto()).isTrue();
        assertThat(res.photoUrl()).isEqualTo("/api/v1/students/10/photo");
        verify(activityService).record(eq(10L), eq("PHOTO_UPDATED"), any());
    }
}
