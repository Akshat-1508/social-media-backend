package com.socialapp.engagement_service.controller;

import com.socialapp.engagement_service.dto.CommentRequest;
import com.socialapp.engagement_service.dto.CommentResponse;
import com.socialapp.engagement_service.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    public ResponseEntity<CommentResponse> add(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @Valid @RequestBody CommentRequest request) {
        if (request.getUserId() != null && !request.getUserId().equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot comment on behalf of another user");
        }
        request.setUserId(authenticatedUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.addComment(request));
    }

    @GetMapping("/by-post/{postId}")
    public ResponseEntity<Page<CommentResponse>> getByPost(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return ResponseEntity.ok(commentService.getByPost(postId, safePage, safeSize));
    }
}
