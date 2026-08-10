package com.socialapp.engagement_service.service;

import com.socialapp.engagement_service.config.RabbitMQConfig;
import com.socialapp.engagement_service.dto.PostSummary;
import com.socialapp.engagement_service.entity.Like;
import com.socialapp.engagement_service.event.PostLikedEvent;
import com.socialapp.engagement_service.repository.LikeRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

@Service
public class LikeService {

    private final LikeRepository likeRepository;
    private final RabbitTemplate rabbitTemplate;
    private final RestTemplate restTemplate;

    public LikeService(LikeRepository likeRepository, RabbitTemplate rabbitTemplate, RestTemplate restTemplate) {
        this.likeRepository = likeRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.restTemplate = restTemplate;
    }

    public void like(Long postId, Long userId) {
        if (likeRepository.existsByPostIdAndUserId(postId, userId)) {
            throw new IllegalArgumentException("Already liked this post");
        }
        likeRepository.save(new Like(postId, userId));

        System.out.println(">>> Calling post-service for postId=" + postId);
        PostSummary post = restTemplate.getForObject(
                "http://post-service/api/posts/" + postId, PostSummary.class
        );
        System.out.println(">>> post-service returned: " + (post == null ? "NULL" : "authorId=" + post.getAuthorId()));

        Long authorId = (post != null) ? post.getAuthorId() : null;

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "post.liked",
                new PostLikedEvent(postId, userId, authorId)
        );
        System.out.println(">>> Published post.liked event, authorId=" + authorId);
    }

    @Transactional   // <-- add this
    public void unlike(Long postId, Long userId) {
        likeRepository.deleteByPostIdAndUserId(postId, userId);
    }

    public long countLikes(Long postId) {
        return likeRepository.countByPostId(postId);
    }
}