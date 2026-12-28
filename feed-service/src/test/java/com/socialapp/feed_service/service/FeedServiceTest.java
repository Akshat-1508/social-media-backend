package com.socialapp.feed_service.service;

import com.socialapp.feed_service.config.RedisConfig;
import com.socialapp.feed_service.dto.FeedItemResponse;
import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedServiceTest {

    @Mock
    private FeedEntryRepository feedEntryRepository;
    @Mock
    private CursorUtil cursorUtil;
    @Mock
    private RedisTemplate<String, FeedPageResponse> feedRedisTemplate;
    @Mock
    private ValueOperations<String, FeedPageResponse> valueOperations;

    @InjectMocks
    private FeedService feedService;

    @Test
    void getFeed_firstPageCacheHit_returnsCachedWithoutHittingDb() {
        FeedPageResponse cached = new FeedPageResponse(List.of(), null, false);
        when(feedRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("feed:1:first")).thenReturn(cached);

        FeedPageResponse result = feedService.getFeed(1L, null);

        assertSame(cached, result);
        verifyNoInteractions(feedEntryRepository);
    }

    @Test
    void getFeed_firstPageCacheMiss_queriesDbSetsHasMoreAndCaches() {
        when(feedRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("feed:1:first")).thenReturn(null);

        List<FeedEntry> rows = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            FeedEntry e = new FeedEntry();
            e.setId(100L - i);
            e.setPostId(50L + i);
            e.setAuthorId(2L);
            e.setContent("post " + i);
            e.setScore(100.0 - i);
            e.setPostCreatedAt(LocalDateTime.now());
            rows.add(e);
        }
        when(feedEntryRepository.findFirstPage(eq(1L), any(PageRequest.class))).thenReturn(rows);
        when(cursorUtil.encode(91.0, 91L)).thenReturn("next-cursor");

        FeedPageResponse result = feedService.getFeed(1L, null);

        assertEquals(10, result.getItems().size());
        assertTrue(result.isHasMore());
        assertEquals("next-cursor", result.getNextCursor());
        verify(valueOperations).set("feed:1:first", result, 2L, TimeUnit.MINUTES);
    }

    @Test
    void getFeed_withCursor_skipsRedisAndQueriesNextPage() {
        when(cursorUtil.decode("abc")).thenReturn(new CursorUtil.Cursor(90.0, 40L));
        when(feedEntryRepository.findNextPage(eq(1L), eq(90.0), eq(40L), any(PageRequest.class)))
                .thenReturn(List.of());

        FeedPageResponse result = feedService.getFeed(1L, "abc");

        assertTrue(result.getItems().isEmpty());
        assertFalse(result.isHasMore());
        assertNull(result.getNextCursor());
        verifyNoInteractions(feedRedisTemplate);
    }

    @Test
    void getFeed_redisReadThrows_fallsBackToDatabase() {
        when(feedRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("feed:1:first")).thenThrow(new RuntimeException("Redis down"));
        when(feedEntryRepository.findFirstPage(eq(1L), any(PageRequest.class))).thenReturn(List.of());

        FeedPageResponse result = feedService.getFeed(1L, null);

        assertNotNull(result);
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void redisConfig_roundTripsFeedPageResponseWithLocalDateTime() {
        RedisConfig config = new RedisConfig();
        RedisTemplate<String, FeedPageResponse> template =
                config.feedRedisTemplate(mock(RedisConnectionFactory.class));
        RedisSerializer<FeedPageResponse> serializer =
                (RedisSerializer<FeedPageResponse>) template.getValueSerializer();

        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 28, 10, 30, 0);
        FeedPageResponse original = new FeedPageResponse(
                List.of(new FeedItemResponse(10L, 2L, "hello redis", 105.0, createdAt)),
                "cursor123",
                true
        );

        byte[] bytes = serializer.serialize(original);
        FeedPageResponse deserialized = serializer.deserialize(bytes);

        assertInstanceOf(FeedPageResponse.class, deserialized);
        assertEquals("cursor123", deserialized.getNextCursor());
        assertTrue(deserialized.isHasMore());
        assertEquals(1, deserialized.getItems().size());
        assertEquals("hello redis", deserialized.getItems().get(0).getContent());
        assertEquals(createdAt, deserialized.getItems().get(0).getPostCreatedAt());
    }
}
