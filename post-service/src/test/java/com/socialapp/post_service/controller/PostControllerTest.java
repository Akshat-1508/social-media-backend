package com.socialapp.post_service.controller;

import com.socialapp.post_service.dto.CreatePostRequest;
import com.socialapp.post_service.dto.PostResponse;
import com.socialapp.post_service.service.PostService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostControllerTest {

    @Mock
    private PostService postService;

    @Test
    void create_mismatchedAuthorId_throws403() {
        PostController controller = new PostController(postService);
        CreatePostRequest req = new CreatePostRequest();
        req.setAuthorId(99L);
        req.setContent("spoofed");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.create(1L, req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(postService);
    }

    @Test
    void create_omittedAuthorId_usesAuthenticatedHeaderAndReturns201() {
        PostController controller = new PostController(postService);
        CreatePostRequest req = new CreatePostRequest();
        req.setContent("legit post");
        PostResponse created = new PostResponse();
        created.setAuthorId(3L);
        when(postService.createPost(req)).thenReturn(created);

        ResponseEntity<PostResponse> response = controller.create(3L, req);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(3L, req.getAuthorId());
    }

    @Test
    void getByAuthor_clampsNegativePageAndCapsLargeSize() {
        PostController controller = new PostController(postService);
        when(postService.getByAuthor(3L, 0, 50)).thenReturn(Page.empty());

        controller.getByAuthor(3L, -5, 10_000);

        verify(postService).getByAuthor(3L, 0, 50);
    }
}
