package com.socialapp.feed_service.listener;

import com.socialapp.feed_service.config.RabbitMQConfig;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.event.PostCreatedEvent;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import com.socialapp.feed_service.service.ScoringService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class PostCreatedListener {

    private final FeedEntryRepository feedEntryRepository;
    private final ScoringService scoringService;
    private final RestTemplate restTemplate;
    private final RedisTemplate<String, Object> redisTemplate;

    public PostCreatedListener(FeedEntryRepository feedEntryRepository, ScoringService scoringService,
                               RestTemplate restTemplate, RedisTemplate<String, Object> redisTemplate) {
        this.feedEntryRepository = feedEntryRepository;
        this.scoringService = scoringService;
        this.restTemplate = restTemplate;
        this.redisTemplate = redisTemplate;
    }

    @RabbitListener(queues = RabbitMQConfig.FEED_POST_CREATED_QUEUE)
    public void handlePostCreated(PostCreatedEvent event) {
        System.out.println(">>> Fan-out starting for postId=" + event.getPostId());

        Long[] followerIds = restTemplate.getForObject(
                "http://user-service/api/follows/followers/" + event.getAuthorId(), Long[].class
        );

        if (followerIds == null || followerIds.length == 0) {
            System.out.println(">>> No followers, nothing to fan out");
            return;
        }

        double initialScore = scoringService.calculateScore(event.getCreatedAt(), 0, 0);

        for (Long followerId : followerIds) {
            FeedEntry entry = new FeedEntry();
            entry.setOwnerUserId(followerId);
            entry.setPostId(event.getPostId());
            entry.setAuthorId(event.getAuthorId());
            entry.setContent(event.getContent());
            entry.setScore(initialScore);
            entry.setPostCreatedAt(event.getCreatedAt());
            feedEntryRepository.save(entry);

            // Invalidate this follower's cached first page - their feed just changed
            redisTemplate.delete("feed:" + followerId + ":first");
        }

        System.out.println(">>> Fanned out to " + followerIds.length + " followers, caches invalidated");
    }
}