package com.socialapp.user_service.service;

import com.socialapp.user_service.config.RabbitMQConfig;
import com.socialapp.user_service.entity.Follow;
import com.socialapp.user_service.event.UserFollowedEvent;
import com.socialapp.user_service.repository.FollowRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class FollowService {

    private final FollowRepository followRepository;
    private final RabbitTemplate rabbitTemplate;

    public FollowService(FollowRepository followRepository, RabbitTemplate rabbitTemplate) {
        this.followRepository = followRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    public void follow(Long followerId, Long followeeId) {
        if (followerId.equals(followeeId)) {
            throw new IllegalArgumentException("You cannot follow yourself");
        }
        if (followRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId)) {
            throw new IllegalArgumentException("Already following this user");
        }
        followRepository.save(new Follow(followerId, followeeId));
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "user.followed",
                new UserFollowedEvent(followerId, followeeId)
        );
    }
    @Transactional
    public void unfollow(Long followerId, Long followeeId) {
        followRepository.deleteByFollowerIdAndFolloweeId(followerId, followeeId);
    }

    public List<Long> getFollowerIds(Long followeeId) {
        return followRepository.findByFolloweeId(followeeId)
                .stream()
                .map(Follow::getFollowerId)
                .toList();
    }
}