package com.socialapp.engagement_service.service;

import com.socialapp.engagement_service.config.RabbitMQConfig;
import com.socialapp.engagement_service.dto.CommentRequest;
import com.socialapp.engagement_service.dto.CommentResponse;
import com.socialapp.engagement_service.dto.PostSummary;
import com.socialapp.engagement_service.entity.Comment;
import com.socialapp.engagement_service.event.CommentAddedEvent;
import com.socialapp.engagement_service.repository.CommentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;
    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private CommentService commentService;

    @Test
    void addComment_validatesPostBeforeSavingAndPublishesEvent() {
        PostSummary post = new PostSummary();
        post.setId(20L);
        post.setAuthorId(8L);

        CommentRequest req = new CommentRequest();
        req.setPostId(20L);
        req.setUserId(3L);
        req.setContent("Nice post!");

        when(restTemplate.getForObject("http://post-service/api/posts/20", PostSummary.class)).thenReturn(post);
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(77L);
            return c;
        });

        CommentResponse response = commentService.addComment(req);

        assertEquals(77L, response.getId());
        assertEquals("Nice post!", response.getContent());

        InOrder order = inOrder(restTemplate, commentRepository, rabbitTemplate);
        order.verify(restTemplate).getForObject("http://post-service/api/posts/20", PostSummary.class);
        order.verify(commentRepository).save(any(Comment.class));
        ArgumentCaptor<CommentAddedEvent> captor = ArgumentCaptor.forClass(CommentAddedEvent.class);
        order.verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE),
                eq("comment.added"),
                captor.capture()
        );
        assertEquals(20L, captor.getValue().getPostId());
        assertEquals(3L, captor.getValue().getCommentedByUserId());
        assertEquals(8L, captor.getValue().getAuthorId());
    }

    @Test
    void addComment_postServiceNull_throws404WithoutSaving() {
        CommentRequest req = new CommentRequest();
        req.setPostId(20L);
        req.setUserId(3L);
        req.setContent("Hello");

        when(restTemplate.getForObject("http://post-service/api/posts/20", PostSummary.class)).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> commentService.addComment(req));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(commentRepository, rabbitTemplate);
    }

    @Test
    void addComment_postServiceDown_throws503WithoutSaving() {
        CommentRequest req = new CommentRequest();
        req.setPostId(20L);
        req.setUserId(3L);
        req.setContent("Hello");

        when(restTemplate.getForObject("http://post-service/api/posts/20", PostSummary.class))
                .thenThrow(new ResourceAccessException("down"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> commentService.addComment(req));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        verifyNoInteractions(commentRepository, rabbitTemplate);
    }
}
