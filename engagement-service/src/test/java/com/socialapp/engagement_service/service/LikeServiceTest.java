package com.socialapp.engagement_service.service;

import com.socialapp.engagement_service.config.RabbitMQConfig;
import com.socialapp.engagement_service.dto.PostSummary;
import com.socialapp.engagement_service.entity.Like;
import com.socialapp.engagement_service.event.PostLikedEvent;
import com.socialapp.engagement_service.repository.LikeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LikeServiceTest {

    @Mock
    private LikeRepository likeRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;
    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private LikeService likeService;

    @Test
    void like_validatesPostBeforeSavingAndPublishesEvent() {
        PostSummary post = new PostSummary();
        post.setId(10L);
        post.setAuthorId(2L);

        when(likeRepository.existsByPostIdAndUserId(10L, 5L)).thenReturn(false);
        when(restTemplate.getForObject("http://post-service/api/posts/10", PostSummary.class)).thenReturn(post);

        likeService.like(10L, 5L);

        InOrder order = inOrder(restTemplate, likeRepository, rabbitTemplate);
        order.verify(restTemplate).getForObject("http://post-service/api/posts/10", PostSummary.class);
        order.verify(likeRepository).save(any(Like.class));
        ArgumentCaptor<PostLikedEvent> captor = ArgumentCaptor.forClass(PostLikedEvent.class);
        order.verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE),
                eq("post.liked"),
                captor.capture()
        );
        assertEquals(10L, captor.getValue().getPostId());
        assertEquals(5L, captor.getValue().getLikedByUserId());
        assertEquals(2L, captor.getValue().getAuthorId());
    }

    @Test
    void like_alreadyLiked_throws409WithoutCallingPostService() {
        when(likeRepository.existsByPostIdAndUserId(10L, 5L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> likeService.like(10L, 5L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verifyNoInteractions(restTemplate, rabbitTemplate);
    }

    @Test
    void like_postNotFound_throws404WithoutSavingOrPublishing() {
        when(likeRepository.existsByPostIdAndUserId(10L, 5L)).thenReturn(false);
        when(restTemplate.getForObject("http://post-service/api/posts/10", PostSummary.class))
                .thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", null, null, null));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> likeService.like(10L, 5L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(likeRepository, never()).save(any());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void like_postServiceDown_throws503WithoutSavingOrPublishing() {
        when(likeRepository.existsByPostIdAndUserId(10L, 5L)).thenReturn(false);
        when(restTemplate.getForObject("http://post-service/api/posts/10", PostSummary.class))
                .thenThrow(new ResourceAccessException("Connection timed out"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> likeService.like(10L, 5L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        verify(likeRepository, never()).save(any());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void like_duplicateRace_throws409WithoutPublishing() {
        PostSummary post = new PostSummary();
        post.setId(10L);
        post.setAuthorId(2L);
        when(likeRepository.existsByPostIdAndUserId(10L, 5L)).thenReturn(false);
        when(restTemplate.getForObject("http://post-service/api/posts/10", PostSummary.class)).thenReturn(post);
        when(likeRepository.save(any(Like.class))).thenThrow(new DataIntegrityViolationException("dup"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> likeService.like(10L, 5L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verifyNoInteractions(rabbitTemplate);
    }
}
