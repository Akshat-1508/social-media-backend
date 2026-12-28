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
import java.util.List;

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

        if (followerIds == null || followerIds.length == 0) {
            log.debug("No followers for authorId={}, skipping fan-out", event.getAuthorId());
            return;
        }

        double initialScore = scoringService.calculateScore(event.getCreatedAt(), 0, 0);
        List<FeedEntry> entries = new ArrayList<>(followerIds.length);
        List<String> keysToDelete = new ArrayList<>(followerIds.length);

        for (Long followerId : followerIds) {
            FeedEntry entry = new FeedEntry();
            entry.setOwnerUserId(followerId);
            entry.setPostId(event.getPostId());
            entry.setAuthorId(event.getAuthorId());
            entry.setContent(event.getContent());
            entry.setScore(initialScore);
            entry.setPostCreatedAt(event.getCreatedAt());
            entries.add(entry);
            keysToDelete.add(FeedService.firstPageCacheKey(followerId));
        }

        feedEntryRepository.saveAll(entries);
        try {
            feedRedisTemplate.delete(keysToDelete);
        } catch (Exception e) {
            log.warn("Failed to invalidate feed caches for postId={}: {}", event.getPostId(), e.getMessage());
        }

        log.info("Fanned out postId={} to {} followers", event.getPostId(), followerIds.length);
    }
}
