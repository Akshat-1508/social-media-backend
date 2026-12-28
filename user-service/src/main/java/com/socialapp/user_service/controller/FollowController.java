package com.socialapp.user_service.controller;

import com.socialapp.user_service.service.FollowService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/follows")
public class FollowController {

    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    @PostMapping
    public ResponseEntity<Void> follow(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @RequestParam(required = false) Long followerId,
            @RequestParam Long followeeId) {
        if (followerId != null && !followerId.equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot follow on behalf of another user");
        }
        followService.follow(authenticatedUserId, followeeId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> unfollow(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @RequestParam(required = false) Long followerId,
            @RequestParam Long followeeId) {
        if (followerId != null && !followerId.equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot unfollow on behalf of another user");
        }
        followService.unfollow(authenticatedUserId, followeeId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/followers/{userId}")
    public ResponseEntity<List<Long>> getFollowers(@PathVariable Long userId) {
        return ResponseEntity.ok(followService.getFollowerIds(userId));
    }
}
