package com.socialapp.engagement_service.service;

import com.socialapp.engagement_service.config.RabbitMQConfig;
import com.socialapp.engagement_service.dto.PostSummary;
import com.socialapp.engagement_service.entity.Like;
import com.socialapp.engagement_service.event.PostLikedEvent;
import com.socialapp.engagement_service.repository.LikeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LikeService {

    private static final Logger log = LoggerFactory.getLogger(LikeService.class);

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
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already liked this post");
        }

        // Validate that the post exists BEFORE persisting the like to avoid orphan rows
        Long authorId = fetchPostAuthorId(postId);

        try {
            likeRepository.save(new Like(postId, userId));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already liked this post");
        }

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "post.liked",
                new PostLikedEvent(postId, userId, authorId)
        );
        log.debug("Published post.liked event for postId={}, userId={}, authorId={}", postId, userId, authorId);
    }

    @Transactional
    public void unlike(Long postId, Long userId) {
        likeRepository.deleteByPostIdAndUserId(postId, userId);
    }

    public long countLikes(Long postId) {
        return likeRepository.countByPostId(postId);
    }

    private Long fetchPostAuthorId(Long postId) {
        try {
            PostSummary post = restTemplate.getForObject(
                    "http://post-service/api/posts/" + postId, PostSummary.class
            );
            if (post == null || post.getAuthorId() == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found");
            }
            return post.getAuthorId();
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.BadRequest e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found");
        } catch (RestClientException e) {
            log.error("Failed to fetch post {} from post-service", postId, e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Post service is temporarily unavailable");
        }
    }
}
