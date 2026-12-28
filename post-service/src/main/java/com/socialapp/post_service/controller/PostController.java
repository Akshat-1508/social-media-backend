package com.socialapp.post_service.controller;

import com.socialapp.post_service.dto.CreatePostRequest;
import com.socialapp.post_service.dto.PostResponse;
import com.socialapp.post_service.service.PostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @Valid @RequestBody CreatePostRequest request) {
        if (request.getAuthorId() != null && !request.getAuthorId().equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot create post on behalf of another user");
        }
        request.setAuthorId(authenticatedUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getById(id));
    }

    @GetMapping("/by-author/{authorId}")
    public ResponseEntity<Page<PostResponse>> getByAuthor(
            @PathVariable Long authorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return ResponseEntity.ok(postService.getByAuthor(authorId, safePage, safeSize));
    }
}
