package com.socialapp.feed_service.listener;

import com.socialapp.feed_service.dto.AuthorPostPage;
import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.entity.FeedEntry;
import com.socialapp.feed_service.event.CommentAddedEvent;
import com.socialapp.feed_service.event.PostCreatedEvent;
import com.socialapp.feed_service.event.PostLikedEvent;
import com.socialapp.feed_service.event.UserFollowedEvent;
import com.socialapp.feed_service.event.UserUnfollowedEvent;
import com.socialapp.feed_service.repository.FeedEntryRepository;
import com.socialapp.feed_service.service.ScoringService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedListenersTest {

    @Mock
    private FeedEntryRepository feedEntryRepository;
    @Mock
    private ScoringService scoringService;
    @Mock
    private RestTemplate restTemplate;
    @Mock
    private RedisTemplate<String, FeedPageResponse> feedRedisTemplate;

    @Test
    @SuppressWarnings("unchecked")
    void handlePostCreated_batchesSaveAllAndInvalidatesFollowerCaches() {
        PostCreatedListener listener = new PostCreatedListener(
                feedEntryRepository, scoringService, restTemplate, feedRedisTemplate);

        PostCreatedEvent event = new PostCreatedEvent();
        event.setPostId(50L);
        event.setAuthorId(1L);
        event.setContent("New post");
        event.setCreatedAt(LocalDateTime.now());

        when(restTemplate.getForObject("http://user-service/api/follows/followers/1", Long[].class))
                .thenReturn(new Long[]{10L, 20L});
        when(scoringService.calculateScore(event.getCreatedAt(), 0, 0)).thenReturn(100.0);

        listener.handlePostCreated(event);

        ArgumentCaptor<List<FeedEntry>> entriesCaptor = ArgumentCaptor.forClass(List.class);
        verify(feedEntryRepository).saveAll(entriesCaptor.capture());
        verify(feedEntryRepository, never()).save(any());
        // Author (1) + 2 followers (10, 20)
        assertEquals(3, entriesCaptor.getValue().size());
        verify(feedRedisTemplate).delete(List.of("feed:1:first", "feed:10:first", "feed:20:first"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void handlePostCreated_noFollowers_stillAddsAuthorOwnFeed() {
        PostCreatedListener listener = new PostCreatedListener(
                feedEntryRepository, scoringService, restTemplate, feedRedisTemplate);

        PostCreatedEvent event = new PostCreatedEvent();
        event.setPostId(50L);
        event.setAuthorId(1L);
        event.setContent("Solo post");
        event.setCreatedAt(LocalDateTime.now());
        when(restTemplate.getForObject("http://user-service/api/follows/followers/1", Long[].class))
                .thenReturn(new Long[]{});
        when(scoringService.calculateScore(event.getCreatedAt(), 0, 0)).thenReturn(100.0);

        listener.handlePostCreated(event);

        ArgumentCaptor<List<FeedEntry>> entriesCaptor = ArgumentCaptor.forClass(List.class);
        verify(feedEntryRepository).saveAll(entriesCaptor.capture());
        assertEquals(1, entriesCaptor.getValue().size());
        assertEquals(1L, entriesCaptor.getValue().get(0).getOwnerUserId());
        verify(feedRedisTemplate).delete(List.of("feed:1:first"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleUserFollowed_backfillsRecentPostsAndInvalidatesCache() {
        FollowListener listener = new FollowListener(
                feedEntryRepository, scoringService, restTemplate, feedRedisTemplate);

        AuthorPostPage.AuthorPostItem item = new AuthorPostPage.AuthorPostItem();
        item.setId(77L);
        item.setAuthorId(2L);
        item.setContent("Existing post");
        item.setCreatedAt(LocalDateTime.now());
        AuthorPostPage page = new AuthorPostPage();
        page.setContent(List.of(item));

        when(restTemplate.getForObject(
                "http://post-service/api/posts/by-author/2?page=0&size=20", AuthorPostPage.class))
                .thenReturn(page);
        when(feedEntryRepository.existsByOwnerUserIdAndPostId(1L, 77L)).thenReturn(false);
        when(scoringService.calculateScore(item.getCreatedAt(), 0, 0)).thenReturn(100.0);

        UserFollowedEvent event = new UserFollowedEvent();
        event.setFollowerId(1L);
        event.setFolloweeId(2L);
        listener.handleUserFollowed(event);

        ArgumentCaptor<List<FeedEntry>> entriesCaptor = ArgumentCaptor.forClass(List.class);
        verify(feedEntryRepository).saveAll(entriesCaptor.capture());
        assertEquals(1, entriesCaptor.getValue().size());
        assertEquals(1L, entriesCaptor.getValue().get(0).getOwnerUserId());
        assertEquals(77L, entriesCaptor.getValue().get(0).getPostId());
        verify(feedRedisTemplate).delete("feed:1:first");
    }

    @Test
    void handleUserUnfollowed_deletesEntriesAndInvalidatesCache() {
        FollowListener listener = new FollowListener(
                feedEntryRepository, scoringService, restTemplate, feedRedisTemplate);

        UserUnfollowedEvent event = new UserUnfollowedEvent();
        event.setFollowerId(1L);
        event.setFolloweeId(2L);
        listener.handleUserUnfollowed(event);

        verify(feedEntryRepository).deleteByOwnerUserIdAndAuthorId(1L, 2L);
        verify(feedRedisTemplate).delete("feed:1:first");
    }

    @Test
    void handlePostLiked_bumpsScoreAndInvalidatesAffectedCaches() {
        EngagementListener listener = new EngagementListener(feedEntryRepository, feedRedisTemplate);
        PostLikedEvent event = new PostLikedEvent();
        event.setPostId(50L);

        when(feedEntryRepository.bumpScoreByPostId(50L, 5.0)).thenReturn(2);
        when(feedEntryRepository.findOwnerUserIdsByPostId(50L)).thenReturn(List.of(10L, 20L));

        listener.handlePostLiked(event);

        verify(feedEntryRepository).bumpScoreByPostId(50L, 5.0);
        verify(feedRedisTemplate).delete(List.of("feed:10:first", "feed:20:first"));
    }

    @Test
    void handleCommentAdded_zeroUpdated_skipsCacheInvalidation() {
        EngagementListener listener = new EngagementListener(feedEntryRepository, feedRedisTemplate);
        CommentAddedEvent event = new CommentAddedEvent();
        event.setPostId(99L);

        when(feedEntryRepository.bumpScoreByPostId(99L, 8.0)).thenReturn(0);

        listener.handleCommentAdded(event);

        verify(feedEntryRepository, never()).findOwnerUserIdsByPostId(anyLong());
        verifyNoInteractions(feedRedisTemplate);
    }
}
