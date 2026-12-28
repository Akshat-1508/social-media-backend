package com.socialapp.feed_service.listener;

import com.socialapp.feed_service.config.RabbitMQConfig;
import com.socialapp.feed_service.dto.AuthorPostPage;
import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.event.UserFollowedEvent;
import com.socialapp.feed_service.event.UserUnfollowedEvent;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import com.socialapp.feed_service.service.FeedService;
import com.socialapp.feed_service.service.ScoringService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Component
public class FollowListener {

    private static final Logger log = LoggerFactory.getLogger(FollowListener.class);
    private static final int BACKFILL_LIMIT = 20;

    private final FeedEntryRepository feedEntryRepository;
    private final ScoringService scoringService;
    private final RestTemplate restTemplate;
    private final RedisTemplate<String, FeedPageResponse> feedRedisTemplate;

    public FollowListener(FeedEntryRepository feedEntryRepository,
                          ScoringService scoringService,
                          RestTemplate restTemplate,
                          RedisTemplate<String, FeedPageResponse> feedRedisTemplate) {
        this.feedEntryRepository = feedEntryRepository;
        this.scoringService = scoringService;
        this.restTemplate = restTemplate;
        this.feedRedisTemplate = feedRedisTemplate;
    }

    @RabbitListener(queues = RabbitMQConfig.FEED_USER_FOLLOWED_QUEUE)
    public void handleUserFollowed(UserFollowedEvent event) {
        Long followerId = event.getFollowerId();
        Long followeeId = event.getFolloweeId();
        if (followerId == null || followeeId == null) {
            return;
        }

        AuthorPostPage page;
        try {
            page = restTemplate.getForObject(
                    "http://post-service/api/posts/by-author/" + followeeId + "?page=0&size=" + BACKFILL_LIMIT,
                    AuthorPostPage.class
            );
        } catch (RestClientException e) {
            log.warn("Failed to backfill posts for followerId={} followeeId={}: {}", followerId, followeeId, e.getMessage());
            return;
        }

        if (page == null || page.getContent() == null || page.getContent().isEmpty()) {
            return;
        }

        List<FeedEntry> toInsert = new ArrayList<>();
        for (AuthorPostPage.AuthorPostItem post : page.getContent()) {
            if (post.getId() == null || feedEntryRepository.existsByOwnerUserIdAndPostId(followerId, post.getId())) {
                continue;
            }
            FeedEntry entry = new FeedEntry();
            entry.setOwnerUserId(followerId);
            entry.setPostId(post.getId());
            entry.setAuthorId(post.getAuthorId() != null ? post.getAuthorId() : followeeId);
            entry.setContent(post.getContent());
            entry.setScore(scoringService.calculateScore(post.getCreatedAt(), 0, 0));
            entry.setPostCreatedAt(post.getCreatedAt());
            toInsert.add(entry);
        }

        if (!toInsert.isEmpty()) {
            feedEntryRepository.saveAll(toInsert);
            invalidateCache(followerId);
            log.info("Backfilled {} posts from followeeId={} into followerId={} feed",
                    toInsert.size(), followeeId, followerId);
        }
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.FEED_USER_UNFOLLOWED_QUEUE)
    public void handleUserUnfollowed(UserUnfollowedEvent event) {
        if (event.getFollowerId() == null || event.getFolloweeId() == null) {
            return;
        }
        feedEntryRepository.deleteByOwnerUserIdAndAuthorId(event.getFollowerId(), event.getFolloweeId());
        invalidateCache(event.getFollowerId());
        log.info("Removed followeeId={} posts from followerId={} feed", event.getFolloweeId(), event.getFollowerId());
    }

    private void invalidateCache(Long userId) {
        try {
            feedRedisTemplate.delete(FeedService.firstPageCacheKey(userId));
        } catch (Exception e) {
            log.warn("Failed to invalidate feed cache for userId={}: {}", userId, e.getMessage());
        }
    }
}
