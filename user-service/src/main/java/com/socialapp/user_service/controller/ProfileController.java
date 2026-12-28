package com.socialapp.user_service.controller;

import com.socialapp.user_service.dto.CreateProfileRequest;
import com.socialapp.user_service.dto.ProfileResponse;
import com.socialapp.user_service.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    public ResponseEntity<ProfileResponse> create(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @Valid @RequestBody CreateProfileRequest request) {
        if (request.getAuthUserId() != null && !request.getAuthUserId().equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot create profile for another user");
        }
        request.setAuthUserId(authenticatedUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(profileService.createProfile(request));
    }

    @GetMapping("/me")
    public ResponseEntity<ProfileResponse> getMe(@RequestHeader("X-User-Id") Long authenticatedUserId) {
        return ResponseEntity.ok(profileService.getByAuthUserId(authenticatedUserId));
    }

    @GetMapping("/by-auth-user/{authUserId}")
    public ResponseEntity<ProfileResponse> getByAuthUserId(@PathVariable Long authUserId) {
        return ResponseEntity.ok(profileService.getByAuthUserId(authUserId));
    }

    @GetMapping("/{username}")
    public ResponseEntity<ProfileResponse> getByUsername(@PathVariable String username) {
        return ResponseEntity.ok(profileService.getByUsername(username));
    }
}
