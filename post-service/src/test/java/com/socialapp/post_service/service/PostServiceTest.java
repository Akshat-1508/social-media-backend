package com.socialapp.post_service.service;

import com.socialapp.post_service.config.RabbitMQConfig;
import com.socialapp.post_service.dto.CreatePostRequest;
import com.socialapp.post_service.dto.PostResponse;
import com.socialapp.post_service.entity.Post;
import com.socialapp.post_service.event.PostCreatedEvent;
import com.socialapp.post_service.repository.PostRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private PostService postService;

    @Test
    void createPost_savesAndPublishesPostCreatedEvent() {
        CreatePostRequest req = new CreatePostRequest();
        req.setAuthorId(4L);
        req.setContent("Hello microservices");
        req.setMediaUrl("https://example.com/img.png");

        when(postRepository.save(any(Post.class))).thenAnswer(inv -> {
            Post p = inv.getArgument(0);
            p.setId(100L);
            return p;
        });

        PostResponse response = postService.createPost(req);

        assertEquals(100L, response.getId());
        assertEquals(4L, response.getAuthorId());
        assertEquals("Hello microservices", response.getContent());

        ArgumentCaptor<PostCreatedEvent> captor = ArgumentCaptor.forClass(PostCreatedEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE),
                eq("post.created"),
                captor.capture()
        );
        assertEquals(100L, captor.getValue().getPostId());
        assertEquals(4L, captor.getValue().getAuthorId());
        assertEquals("Hello microservices", captor.getValue().getContent());
    }

    @Test
    void getById_missing_throws404() {
        when(postRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> postService.getById(999L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getByAuthor_returnsMappedPage() {
        Post post = new Post();
        post.setId(1L);
        post.setAuthorId(4L);
        post.setContent("First post");
        when(postRepository.findByAuthorIdOrderByCreatedAtDesc(4L, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(post)));

        Page<PostResponse> page = postService.getByAuthor(4L, 0, 10);

        assertEquals(1, page.getTotalElements());
        assertEquals("First post", page.getContent().get(0).getContent());
    }
}
