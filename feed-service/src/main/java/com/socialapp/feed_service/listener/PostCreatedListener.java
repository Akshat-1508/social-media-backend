package com.socialapp.feed_service.listener;

import com.socialapp.feed_service.config.RabbitMQConfig;
import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.event.PostCreatedEvent;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import com.socialapp.feed_service.service.FeedService;
import com.socialapp.feed_service.service.ScoringService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class PostCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(PostCreatedListener.class);

    private final FeedEntryRepository feedEntryRepository;
    private final ScoringService scoringService;
    private final RestTemplate restTemplate;
    private final RedisTemplate<String, FeedPageResponse> feedRedisTemplate;

    public PostCreatedListener(FeedEntryRepository feedEntryRepository,
                               ScoringService scoringService,
                               RestTemplate restTemplate,
                               RedisTemplate<String, FeedPageResponse> feedRedisTemplate) {
        this.feedEntryRepository = feedEntryRepository;
        this.scoringService = scoringService;
        this.restTemplate = restTemplate;
        this.feedRedisTemplate = feedRedisTemplate;
    }

    @RabbitListener(queues = RabbitMQConfig.FEED_POST_CREATED_QUEUE)
    public void handlePostCreated(PostCreatedEvent event) {
        log.debug("Fan-out starting for postId={}", event.getPostId());

        Long[] followerIds = restTemplate.getForObject(
                "http://user-service/api/follows/followers/" + event.getAuthorId(), Long[].class
        );

        // Include the author so their own posts also appear in their feed
        Set<Long> targetUserIds = new LinkedHashSet<>();
        targetUserIds.add(event.getAuthorId());
        if (followerIds != null) {
            targetUserIds.addAll(Arrays.asList(followerIds));
        }

        double initialScore = scoringService.calculateScore(event.getCreatedAt(), 0, 0);
        List<FeedEntry> entries = new ArrayList<>(targetUserIds.size());
        List<String> keysToDelete = new ArrayList<>(targetUserIds.size());

        for (Long targetUserId : targetUserIds) {
            FeedEntry entry = new FeedEntry();
            entry.setOwnerUserId(targetUserId);
            entry.setPostId(event.getPostId());
            entry.setAuthorId(event.getAuthorId());
            entry.setContent(event.getContent());
            entry.setScore(initialScore);
            entry.setPostCreatedAt(event.getCreatedAt());
            entries.add(entry);
            keysToDelete.add(FeedService.firstPageCacheKey(targetUserId));
        }

        feedEntryRepository.saveAll(entries);
        try {
            feedRedisTemplate.delete(keysToDelete);
        } catch (Exception e) {
            log.warn("Failed to invalidate feed caches for postId={}: {}", event.getPostId(), e.getMessage());
        }

        log.info("Fanned out postId={} to {} feeds", event.getPostId(), targetUserIds.size());
    }
}
