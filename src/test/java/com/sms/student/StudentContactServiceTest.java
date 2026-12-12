package com.sms.student;

import com.sms.student.api.dto.StudentProfileDto.ContactRequest;
import com.sms.student.api.dto.StudentProfileDto.ContactResponse;
import com.sms.student.domain.StudentContact;
import com.sms.student.domain.StudentContactRepository;
import com.sms.student.domain.StudentRepository;
import com.sms.student.service.StudentActivityService;
import com.sms.student.service.StudentContactService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentContactServiceTest {

    @Mock private StudentContactRepository contactRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private StudentActivityService activityService;

    @InjectMocks private StudentContactService contactService;

    @Test
    void addingPrimaryContactDemotesPreviousPrimary() {
        StudentContact oldPrimary = StudentContact.builder().id(1L).studentId(5L).name("Old").primaryContact(true).build();
        when(studentRepository.existsById(5L)).thenReturn(true);
        when(contactRepository.findFirstByStudentIdAndPrimaryContactTrue(5L)).thenReturn(Optional.of(oldPrimary));
        when(contactRepository.save(any(StudentContact.class))).thenAnswer(inv -> inv.getArgument(0));

        ContactResponse res = contactService.addContact(5L, new ContactRequest(
                "MOTHER", "Sunita Sharma", "9876543210", null, "sunita@test.com", true, true, true, true));

        assertThat(oldPrimary.isPrimaryContact()).isFalse();
        assertThat(res.primaryContact()).isTrue();
        assertThat(res.whatsappNumber()).isEqualTo("9876543210");
        verify(activityService).record(5L, "CONTACT_ADDED", "Added MOTHER contact: Sunita Sharma");
    }
}
