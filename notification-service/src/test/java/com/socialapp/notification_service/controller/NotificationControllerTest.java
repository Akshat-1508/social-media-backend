package com.socialapp.notification_service.controller;

import com.socialapp.notification_service.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Test
    void getForUser_mismatchedRecipientId_throws403() {
        NotificationController controller = new NotificationController(notificationRepository);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getForUser(1L, 2L, 0, 10));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(notificationRepository);
    }

    @Test
    void getForUser_clampsPageAndCapsSize() {
        NotificationController controller = new NotificationController(notificationRepository);
        when(notificationRepository.findByRecipientIdOrderByCreatedAtDesc(1L, PageRequest.of(0, 50)))
                .thenReturn(Page.empty());

        controller.getForUser(1L, 1L, -2, 999);

        verify(notificationRepository).findByRecipientIdOrderByCreatedAtDesc(1L, PageRequest.of(0, 50));
    }
}
