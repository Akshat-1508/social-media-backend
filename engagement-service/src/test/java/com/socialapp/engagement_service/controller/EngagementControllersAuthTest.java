package com.socialapp.engagement_service.controller;

import com.socialapp.engagement_service.dto.CommentRequest;
import com.socialapp.engagement_service.service.CommentService;
import com.socialapp.engagement_service.service.LikeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EngagementControllersAuthTest {

    @Mock
    private LikeService likeService;
    @Mock
    private CommentService commentService;

    @Test
    void likeAndUnlike_mismatchedUserId_throws403() {
        LikeController controller = new LikeController(likeService);

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> controller.like(1L, 10L, 2L)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> controller.unlike(1L, 10L, 2L)).getStatusCode());
        verifyNoInteractions(likeService);
    }

    @Test
    void commentAdd_mismatchedUserId_throws403() {
        CommentController controller = new CommentController(commentService);
        CommentRequest req = new CommentRequest();
        req.setPostId(10L);
        req.setUserId(99L);
        req.setContent("spoofed");

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> controller.add(1L, req)).getStatusCode());
        verifyNoInteractions(commentService);
    }

    @Test
    void commentGetByPost_clampsPageAndCapsSize() {
        CommentController controller = new CommentController(commentService);
        when(commentService.getByPost(10L, 0, 50)).thenReturn(Page.empty());

        controller.getByPost(10L, -1, 500);

        verify(commentService).getByPost(10L, 0, 50);
    }
}
