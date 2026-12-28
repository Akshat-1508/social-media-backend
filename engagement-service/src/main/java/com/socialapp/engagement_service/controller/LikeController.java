package com.socialapp.engagement_service.controller;

import com.socialapp.engagement_service.service.LikeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/likes")
public class LikeController {

    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @PostMapping
    public ResponseEntity<Void> like(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @RequestParam Long postId,
            @RequestParam(required = false) Long userId) {
        if (userId != null && !userId.equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot like on behalf of another user");
        }
        likeService.like(postId, authenticatedUserId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> unlike(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @RequestParam Long postId,
            @RequestParam(required = false) Long userId) {
        if (userId != null && !userId.equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot unlike on behalf of another user");
        }
        likeService.unlike(postId, authenticatedUserId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/count/{postId}")
    public ResponseEntity<Long> countLikes(@PathVariable Long postId) {
        return ResponseEntity.ok(likeService.countLikes(postId));
    }
}
