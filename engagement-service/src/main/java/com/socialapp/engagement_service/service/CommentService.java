package com.socialapp.engagement_service.service;

import com.socialapp.engagement_service.config.RabbitMQConfig;
import com.socialapp.engagement_service.dto.CommentRequest;
import com.socialapp.engagement_service.dto.CommentResponse;
import com.socialapp.engagement_service.dto.PostSummary;
import com.socialapp.engagement_service.entity.Comment;
import com.socialapp.engagement_service.event.CommentAddedEvent;
import com.socialapp.engagement_service.repository.CommentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CommentService {

    private static final Logger log = LoggerFactory.getLogger(CommentService.class);

    private final CommentRepository commentRepository;
    private final RabbitTemplate rabbitTemplate;
    private final RestTemplate restTemplate;

    public CommentService(CommentRepository commentRepository, RabbitTemplate rabbitTemplate, RestTemplate restTemplate) {
        this.commentRepository = commentRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.restTemplate = restTemplate;
    }

    public CommentResponse addComment(CommentRequest request) {
        // Validate that the post exists BEFORE persisting the comment to avoid orphan rows
        Long authorId = fetchPostAuthorId(request.getPostId());

        Comment comment = new Comment();
        comment.setPostId(request.getPostId());
        comment.setUserId(request.getUserId());
        comment.setContent(request.getContent());
        commentRepository.save(comment);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "comment.added",
                new CommentAddedEvent(comment.getPostId(), comment.getUserId(), comment.getContent(), authorId)
        );
        log.debug("Published comment.added event for postId={}, userId={}, authorId={}",
                comment.getPostId(), comment.getUserId(), authorId);

        return toResponse(comment);
    }

    public Page<CommentResponse> getByPost(Long postId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return commentRepository.findByPostIdOrderByCreatedAtDesc(postId, pageable)
                .map(this::toResponse);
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

    private CommentResponse toResponse(Comment comment) {
        CommentResponse response = new CommentResponse();
        response.setId(comment.getId());
        response.setPostId(comment.getPostId());
        response.setUserId(comment.getUserId());
        response.setContent(comment.getContent());
        response.setCreatedAt(comment.getCreatedAt());
        return response;
    }
}
