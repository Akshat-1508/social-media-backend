package com.socialapp.feed_service.service;

import com.socialapp.feed_service.dto.FeedItemResponse;
import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class FeedService {

    private static final Logger log = LoggerFactory.getLogger(FeedService.class);
    private static final int PAGE_SIZE = 10;
    private static final long CACHE_TTL_MINUTES = 2;

    private final FeedEntryRepository feedEntryRepository;
    private final CursorUtil cursorUtil;
    private final RedisTemplate<String, FeedPageResponse> feedRedisTemplate;

    public FeedService(FeedEntryRepository feedEntryRepository,
                       CursorUtil cursorUtil,
                       RedisTemplate<String, FeedPageResponse> feedRedisTemplate) {
        this.feedEntryRepository = feedEntryRepository;
        this.cursorUtil = cursorUtil;
        this.feedRedisTemplate = feedRedisTemplate;
    }

    public FeedPageResponse getFeed(Long ownerUserId, String cursor) {
        boolean isFirstPage = (cursor == null || cursor.isBlank());
        String cacheKey = firstPageCacheKey(ownerUserId);

        if (isFirstPage) {
            try {
                FeedPageResponse cached = feedRedisTemplate.opsForValue().get(cacheKey);
                if (cached != null) {
                    log.debug("Feed cache HIT for userId={}", ownerUserId);
                    return cached;
                }
                log.debug("Feed cache MISS for userId={}", ownerUserId);
            } catch (Exception e) {
                log.warn("Failed to read feed cache for userId={}: {}", ownerUserId, e.getMessage());
            }
        }

        FeedPageResponse response = buildFeedFromDatabase(ownerUserId, cursor);

        if (isFirstPage) {
            try {
                feedRedisTemplate.opsForValue().set(cacheKey, response, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
                log.debug("Cached first feed page for key={}", cacheKey);
            } catch (Exception e) {
                log.warn("Failed to write feed cache for userId={}: {}", ownerUserId, e.getMessage());
            }
        }

        return response;
    }

    public static String firstPageCacheKey(Long ownerUserId) {
        return "feed:" + ownerUserId + ":first";
    }

    private FeedPageResponse buildFeedFromDatabase(Long ownerUserId, String cursor) {
        Pageable pageable = PageRequest.of(0, PAGE_SIZE + 1);
        List<FeedEntry> entries;

        if (cursor == null || cursor.isBlank()) {
            entries = feedEntryRepository.findFirstPage(ownerUserId, pageable);
        } else {
            CursorUtil.Cursor decoded = cursorUtil.decode(cursor);
            entries = feedEntryRepository.findNextPage(ownerUserId, decoded.score(), decoded.id(), pageable);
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
