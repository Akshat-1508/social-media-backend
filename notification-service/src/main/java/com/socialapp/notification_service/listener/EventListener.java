package com.socialapp.notification_service.listener;

import com.socialapp.notification_service.config.RabbitMQConfig;
import com.socialapp.notification_service.entity.Notification;
import com.socialapp.notification_service.event.CommentAddedEvent;
import com.socialapp.notification_service.event.PostLikedEvent;
import com.socialapp.notification_service.event.UserFollowedEvent;
import com.socialapp.notification_service.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EventListener {

    private static final Logger log = LoggerFactory.getLogger(EventListener.class);

    private final NotificationRepository notificationRepository;

    public EventListener(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.POST_LIKED_QUEUE)
    public void handlePostLiked(PostLikedEvent event) {
        if (event.getAuthorId() != null && !event.getAuthorId().equals(event.getLikedByUserId())) {
            save(event.getAuthorId(), event.getLikedByUserId(), "POST_LIKED", event.getPostId(), "Someone liked your post");
            log.debug("Saved POST_LIKED notification for recipientId={}, postId={}", event.getAuthorId(), event.getPostId());
        } else {
            log.debug("Skipped POST_LIKED notification for postId={} (null author or self-like)", event.getPostId());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.COMMENT_ADDED_QUEUE)
    public void handleCommentAdded(CommentAddedEvent event) {
        if (event.getAuthorId() != null && !event.getAuthorId().equals(event.getCommentedByUserId())) {
            save(event.getAuthorId(), event.getCommentedByUserId(), "COMMENT_ADDED", event.getPostId(), "Someone commented on your post");
            log.debug("Saved COMMENT_ADDED notification for recipientId={}, postId={}", event.getAuthorId(), event.getPostId());
        } else {
            log.debug("Skipped COMMENT_ADDED notification for postId={} (null author or self-comment)", event.getPostId());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.USER_FOLLOWED_QUEUE)
    public void handleUserFollowed(UserFollowedEvent event) {
        save(event.getFolloweeId(), event.getFollowerId(), "USER_FOLLOWED", null, "You have a new follower");
        log.debug("Saved USER_FOLLOWED notification for recipientId={}, actorId={}", event.getFolloweeId(), event.getFollowerId());
    }

    private void save(Long recipientId, Long actorId, String type, Long referenceId, String message) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId);
        notification.setActorId(actorId);
        notification.setType(type);
        notification.setReferenceId(referenceId);
        notification.setMessage(message);
        notificationRepository.save(notification);
    }
}
