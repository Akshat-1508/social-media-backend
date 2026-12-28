package com.socialapp.user_service.service;

import com.socialapp.user_service.config.RabbitMQConfig;
import com.socialapp.user_service.entity.Follow;
import com.socialapp.user_service.event.UserFollowedEvent;
import com.socialapp.user_service.event.UserUnfollowedEvent;
import com.socialapp.user_service.repository.FollowRepository;
import com.socialapp.user_service.repository.ProfileRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FollowService {

    private final FollowRepository followRepository;
    private final ProfileRepository profileRepository;
    private final RabbitTemplate rabbitTemplate;

    public FollowService(FollowRepository followRepository,
                         ProfileRepository profileRepository,
                         RabbitTemplate rabbitTemplate) {
        this.followRepository = followRepository;
        this.profileRepository = profileRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    public void follow(Long followerId, Long followeeId) {
        if (followerId.equals(followeeId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot follow yourself");
        }
        if (!profileRepository.existsByAuthUserId(followeeId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Target user profile not found");
        }
        if (followRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already following this user");
        }
        try {
            followRepository.save(new Follow(followerId, followeeId));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already following this user");
        }
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "user.followed",
                new UserFollowedEvent(followerId, followeeId)
        );
    }

    @Transactional
    public void unfollow(Long followerId, Long followeeId) {
        followRepository.deleteByFollowerIdAndFolloweeId(followerId, followeeId);
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "user.unfollowed",
                new UserUnfollowedEvent(followerId, followeeId)
        );
    }

    public List<Long> getFollowerIds(Long followeeId) {
        return followRepository.findByFolloweeId(followeeId)
                .stream()
                .map(Follow::getFollowerId)
                .toList();
    }
}
