package com.socialapp.feed_service.listener;

import com.socialapp.feed_service.config.RabbitMQConfig;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.event.CommentAddedEvent;
import com.socialapp.feed_service.event.PostLikedEvent;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EngagementListener {

    private final FeedEntryRepository feedEntryRepository;

    public EngagementListener(FeedEntryRepository feedEntryRepository) {
        this.feedEntryRepository = feedEntryRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.FEED_POST_LIKED_QUEUE)
    public void handlePostLiked(PostLikedEvent event) {
        bumpScore(event.getPostId(), 5.0);
        System.out.println(">>> Bumped score for postId=" + event.getPostId() + " (like)");
    }

    @RabbitListener(queues = RabbitMQConfig.FEED_COMMENT_ADDED_QUEUE)
    public void handleCommentAdded(CommentAddedEvent event) {
        bumpScore(event.getPostId(), 8.0);
        System.out.println(">>> Bumped score for postId=" + event.getPostId() + " (comment)");
    }


    private void bumpScore(Long postId, double amount) {
        List<FeedEntry> entries = feedEntryRepository.findByPostId(postId);
        for (FeedEntry entry : entries) {
            entry.setScore(entry.getScore() + amount);
            feedEntryRepository.save(entry);
        }
    }
}