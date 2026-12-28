package com.socialapp.notification_service.listener;

import com.socialapp.notification_service.entity.Notification;
import com.socialapp.notification_service.event.CommentAddedEvent;
import com.socialapp.notification_service.event.PostLikedEvent;
import com.socialapp.notification_service.event.UserFollowedEvent;
import com.socialapp.notification_service.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventListenerTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private EventListener eventListener;

    @Test
    void handlePostLiked_differentActor_savesNotification() {
        eventListener.handlePostLiked(new PostLikedEvent(10L, 2L, 1L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(1L, captor.getValue().getRecipientId());
        assertEquals(2L, captor.getValue().getActorId());
        assertEquals("POST_LIKED", captor.getValue().getType());
        assertEquals(10L, captor.getValue().getReferenceId());
    }

    @Test
    void handlePostLiked_selfLikeOrNullAuthor_skipsSaving() {
        eventListener.handlePostLiked(new PostLikedEvent(10L, 1L, 1L));
        eventListener.handlePostLiked(new PostLikedEvent(10L, 2L, null));
        verifyNoInteractions(notificationRepository);
    }

    @Test
    void handleCommentAdded_differentActor_savesNotification() {
        eventListener.handleCommentAdded(new CommentAddedEvent(15L, 3L, "Great!", 1L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals("COMMENT_ADDED", captor.getValue().getType());
        assertEquals(15L, captor.getValue().getReferenceId());
        assertEquals(1L, captor.getValue().getRecipientId());
    }

    @Test
    void handleCommentAdded_selfComment_skipsSaving() {
        eventListener.handleCommentAdded(new CommentAddedEvent(15L, 1L, "Oops", 1L));
        verifyNoInteractions(notificationRepository);
    }

    @Test
    void handleUserFollowed_savesNotification() {
        eventListener.handleUserFollowed(new UserFollowedEvent(4L, 9L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(9L, captor.getValue().getRecipientId());
        assertEquals(4L, captor.getValue().getActorId());
        assertEquals("USER_FOLLOWED", captor.getValue().getType());
        assertNull(captor.getValue().getReferenceId());
    }
}
