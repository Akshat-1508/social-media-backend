package com.socialapp.post_service.service;

import com.socialapp.post_service.config.RabbitMQConfig;
import com.socialapp.post_service.dto.CreatePostRequest;
import com.socialapp.post_service.dto.PostResponse;
import com.socialapp.post_service.entity.Post;
import com.socialapp.post_service.event.PostCreatedEvent;
import com.socialapp.post_service.repository.PostRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final RabbitTemplate rabbitTemplate;

    public PostService(PostRepository postRepository, RabbitTemplate rabbitTemplate) {
        this.postRepository = postRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    public PostResponse createPost(CreatePostRequest request) {
        Post post = new Post();
        post.setAuthorId(request.getAuthorId());
        post.setContent(request.getContent());
        post.setMediaUrl(request.getMediaUrl());
        postRepository.save(post);

        PostCreatedEvent event = new PostCreatedEvent(
                post.getId(), post.getAuthorId(), post.getContent(), post.getCreatedAt()
        );
        rabbitTemplate.convertAndSend(RabbitMQConfig.SOCIAL_EVENTS_EXCHANGE, "post.created", event);

        return toResponse(post);
    }

    public PostResponse getById(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
        return toResponse(post);
    }

    public Page<PostResponse> getByAuthor(Long authorId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return postRepository.findByAuthorIdOrderByCreatedAtDesc(authorId, pageable)
                .map(this::toResponse);
    }

    private PostResponse toResponse(Post post) {
        PostResponse response = new PostResponse();
        response.setId(post.getId());
        response.setAuthorId(post.getAuthorId());
        response.setContent(post.getContent());
        response.setMediaUrl(post.getMediaUrl());
        response.setCreatedAt(post.getCreatedAt());
        return response;
    }
}