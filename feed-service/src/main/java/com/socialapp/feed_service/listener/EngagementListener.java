package com.socialapp.feed_service.listener;

import com.socialapp.feed_service.config.RabbitMQConfig;
import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.event.CommentAddedEvent;
import com.socialapp.feed_service.event.PostLikedEvent;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import com.socialapp.feed_service.service.FeedService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class EngagementListener {

    private static final Logger log = LoggerFactory.getLogger(EngagementListener.class);

    private final FeedEntryRepository feedEntryRepository;
    private final RedisTemplate<String, FeedPageResponse> feedRedisTemplate;

    public EngagementListener(FeedEntryRepository feedEntryRepository,
                              RedisTemplate<String, FeedPageResponse> feedRedisTemplate) {
        this.feedEntryRepository = feedEntryRepository;
        this.feedRedisTemplate = feedRedisTemplate;
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.FEED_POST_LIKED_QUEUE)
    public void handlePostLiked(PostLikedEvent event) {
        bumpScoreAndInvalidateCache(event.getPostId(), 5.0, "like");
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.FEED_COMMENT_ADDED_QUEUE)
    public void handleCommentAdded(CommentAddedEvent event) {
        bumpScoreAndInvalidateCache(event.getPostId(), 8.0, "comment");
    }

    private void bumpScoreAndInvalidateCache(Long postId, double amount, String reason) {
        int updated = feedEntryRepository.bumpScoreByPostId(postId, amount);
        if (updated == 0) {
            return;
        }
        List<Long> ownerIds = feedEntryRepository.findOwnerUserIdsByPostId(postId);
        List<String> keys = ownerIds.stream().map(FeedService::firstPageCacheKey).toList();
        try {
            feedRedisTemplate.delete(keys);
        } catch (Exception e) {
            log.warn("Failed to invalidate feed cache for postId={} ({}): {}", postId, reason, e.getMessage());
        }
        log.debug("Bumped score by {} for postId={} ({}) across {} feed entries", amount, postId, reason, updated);
    }
}
