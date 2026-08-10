package com.socialapp.engagement_service.service;

import com.socialapp.engagement_service.config.RabbitMQConfig;
import com.socialapp.engagement_service.dto.CommentRequest;
import com.socialapp.engagement_service.dto.CommentResponse;
import com.socialapp.engagement_service.dto.PostSummary;
import com.socialapp.engagement_service.entity.Comment;
import com.socialapp.engagement_service.event.CommentAddedEvent;
import com.socialapp.engagement_service.repository.CommentRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final RabbitTemplate rabbitTemplate;
    private final RestTemplate restTemplate;

    public CommentService(CommentRepository commentRepository, RabbitTemplate rabbitTemplate, RestTemplate restTemplate) {
        this.commentRepository = commentRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.restTemplate = restTemplate;
    }

    public CommentResponse addComment(CommentRequest request) {
        Comment comment = new Comment();
        comment.setPostId(request.getPostId());
        comment.setUserId(request.getUserId());
        comment.setContent(request.getContent());
        commentRepository.save(comment);

        PostSummary post = restTemplate.getForObject(
                "http://post-service/api/posts/" + comment.getPostId(), PostSummary.class
        );
        Long authorId = (post != null) ? post.getAuthorId() : null;

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "comment.added",
                new CommentAddedEvent(comment.getPostId(), comment.getUserId(), comment.getContent(), authorId)
        );

        return toResponse(comment);
    }

    public Page<CommentResponse> getByPost(Long postId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return commentRepository.findByPostIdOrderByCreatedAtDesc(postId, pageable)
                .map(this::toResponse);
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