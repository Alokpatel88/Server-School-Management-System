package com.sms.notification;

import com.sms.notification.domain.NotificationLog;
import com.sms.notification.domain.NotificationLogRepository;
import com.sms.notification.domain.NotificationTemplateRepository;
import com.sms.notification.provider.InAppNotificationProvider;
import com.sms.notification.provider.WhatsAppNotificationProvider;
import com.sms.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationLogRepository logRepository;
    @Mock private NotificationTemplateRepository templateRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(
                logRepository,
                templateRepository,
                List.of(new InAppNotificationProvider(), new WhatsAppNotificationProvider("", ""))
        );
    }

    @Test
    void skipsDuplicateNotificationWhenDedupKeyAlreadyExists() {
        when(logRepository.existsByDedupKey("ABSENT:501:IN_APP")).thenReturn(true);

        notificationService.dispatch(new NotificationDispatchRequest(
                "ABSENT:501:IN_APP", 10L, "Parent", "IN_APP", "STUDENT_ABSENT", "Alert", "Absent today"));

        verify(logRepository, never()).save(any());
    }

    @Test
    void degradesGracefullyWhenWhatsAppCredentialsNotConfigured() {
        when(logRepository.existsByDedupKey("ABSENT:502:WHATSAPP")).thenReturn(false);
        when(logRepository.save(any(NotificationLog.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.dispatch(new NotificationDispatchRequest(
                "ABSENT:502:WHATSAPP", 10L, "9876543210", "WHATSAPP", "STUDENT_ABSENT", "Alert", "Absent today"));

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(logRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationLog.STATUS_SKIPPED_UNCONFIGURED);
    }
}
