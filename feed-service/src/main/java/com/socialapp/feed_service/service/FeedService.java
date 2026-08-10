package com.socialapp.feed_service.service;

import com.socialapp.feed_service.dto.FeedItemResponse;
import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class FeedService {

    private static final int PAGE_SIZE = 10;
    private static final long CACHE_TTL_MINUTES = 2;

    private final FeedEntryRepository feedEntryRepository;
    private final CursorUtil cursorUtil;
    private final RedisTemplate<String, Object> redisTemplate;

    public FeedService(FeedEntryRepository feedEntryRepository, CursorUtil cursorUtil, RedisTemplate<String, Object> redisTemplate) {
        this.feedEntryRepository = feedEntryRepository;
        this.cursorUtil = cursorUtil;
        this.redisTemplate = redisTemplate;
    }

    public FeedPageResponse getFeed(Long ownerUserId, String cursor) {
        boolean isFirstPage = (cursor == null || cursor.isBlank());
        String cacheKey = "feed:" + ownerUserId + ":first";

        if (isFirstPage) {
            try {
                FeedPageResponse cached = (FeedPageResponse) redisTemplate.opsForValue().get(cacheKey);
                if (cached != null) {
                    System.out.println(">>> Cache HIT for user " + ownerUserId);
                    return cached;
                }
                System.out.println(">>> Cache MISS for user " + ownerUserId);
            } catch (Exception e) {
                System.out.println(">>> FAILED to read cache: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                e.printStackTrace();
            }
        }

        FeedPageResponse response = buildFeedFromDatabase(ownerUserId, cursor);

        if (isFirstPage) {
            try {
                redisTemplate.opsForValue().set(cacheKey, response, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
                System.out.println(">>> Cached feed for key: " + cacheKey);
            } catch (Exception e) {
                System.out.println(">>> FAILED to write cache: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                e.printStackTrace();
            }
        }

        return response;
    }

    private FeedPageResponse buildFeedFromDatabase(Long ownerUserId, String cursor) {
        Pageable pageable = PageRequest.of(0, PAGE_SIZE + 1);
        List<FeedEntry> entries;

        if (cursor == null || cursor.isBlank()) {
            entries = feedEntryRepository.findFirstPage(ownerUserId, pageable);
        } else {
            double[] decoded = cursorUtil.decode(cursor);
            entries = feedEntryRepository.findNextPage(ownerUserId, decoded[0], (long) decoded[1], pageable);
        }

        boolean hasMore = entries.size() > PAGE_SIZE;
        List<FeedEntry> pageEntries = hasMore ? entries.subList(0, PAGE_SIZE) : entries;

        List<FeedItemResponse> items = pageEntries.stream()
                .map(e -> new FeedItemResponse(e.getPostId(), e.getAuthorId(), e.getContent(), e.getScore(), e.getPostCreatedAt()))
                .toList();

        String nextCursor = null;
        if (hasMore && !pageEntries.isEmpty()) {
            FeedEntry last = pageEntries.get(pageEntries.size() - 1);
            nextCursor = cursorUtil.encode(last.getScore(), last.getId());
        }

        return new FeedPageResponse(items, nextCursor, hasMore);
    }
}