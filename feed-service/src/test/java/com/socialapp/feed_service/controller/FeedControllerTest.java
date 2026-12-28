package com.socialapp.feed_service.controller;

import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.service.FeedService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedControllerTest {

    @Mock
    private FeedService feedService;

    @Test
    void getFeed_mismatchedUserId_throws403() {
        FeedController controller = new FeedController(feedService);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getFeed(1L, 2L, null));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(feedService);
    }

    @Test
    void getFeed_matchingUserId_delegatesToService() {
        FeedController controller = new FeedController(feedService);
        FeedPageResponse expected = new FeedPageResponse(List.of(), null, false);
        when(feedService.getFeed(1L, "cursor")).thenReturn(expected);

        assertSame(expected, controller.getFeed(1L, 1L, "cursor").getBody());
    }
}
