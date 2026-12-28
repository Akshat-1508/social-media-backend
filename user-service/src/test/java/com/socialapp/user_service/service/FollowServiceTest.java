package com.socialapp.user_service.service;

import com.socialapp.user_service.config.RabbitMQConfig;
import com.socialapp.user_service.entity.Follow;
import com.socialapp.user_service.event.UserFollowedEvent;
import com.socialapp.user_service.event.UserUnfollowedEvent;
import com.socialapp.user_service.repository.FollowRepository;
import com.socialapp.user_service.repository.ProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    @Mock
    private FollowRepository followRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private FollowService followService;

    @Test
    void follow_valid_savesAndPublishesEvent() {
        when(profileRepository.existsByAuthUserId(2L)).thenReturn(true);
        when(followRepository.existsByFollowerIdAndFolloweeId(1L, 2L)).thenReturn(false);

        followService.follow(1L, 2L);

        verify(followRepository).save(any(Follow.class));
        ArgumentCaptor<UserFollowedEvent> eventCaptor = ArgumentCaptor.forClass(UserFollowedEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE),
                eq("user.followed"),
                eventCaptor.capture()
        );
        assertEquals(1L, eventCaptor.getValue().getFollowerId());
        assertEquals(2L, eventCaptor.getValue().getFolloweeId());
    }

    @Test
    void follow_self_throws400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> followService.follow(1L, 1L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(followRepository, rabbitTemplate);
    }

    @Test
    void follow_missingTargetProfile_throws404() {
        when(profileRepository.existsByAuthUserId(2L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> followService.follow(1L, 2L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(followRepository, never()).save(any());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void follow_alreadyFollowing_throws409() {
        when(profileRepository.existsByAuthUserId(2L)).thenReturn(true);
        when(followRepository.existsByFollowerIdAndFolloweeId(1L, 2L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> followService.follow(1L, 2L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(followRepository, never()).save(any());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void unfollow_deletesRelationshipAndPublishesEvent() {
        followService.unfollow(1L, 2L);
        verify(followRepository).deleteByFollowerIdAndFolloweeId(1L, 2L);
        ArgumentCaptor<UserUnfollowedEvent> captor = ArgumentCaptor.forClass(UserUnfollowedEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE),
                eq("user.unfollowed"),
                captor.capture()
        );
        assertEquals(1L, captor.getValue().getFollowerId());
        assertEquals(2L, captor.getValue().getFolloweeId());
    }

    @Test
    void getFollowerIds_mapsEntitiesToIds() {
        when(followRepository.findByFolloweeId(2L))
                .thenReturn(List.of(new Follow(10L, 2L), new Follow(20L, 2L)));

        assertEquals(List.of(10L, 20L), followService.getFollowerIds(2L));
    }
}
