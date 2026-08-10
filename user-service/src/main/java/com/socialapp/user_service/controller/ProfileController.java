package com.socialapp.user_service.controller;

import com.socialapp.user_service.dto.CreateProfileRequest;
import com.socialapp.user_service.dto.ProfileResponse;
import com.socialapp.user_service.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    public ResponseEntity<ProfileResponse> create(@Valid @RequestBody CreateProfileRequest request) {
        return ResponseEntity.ok(profileService.createProfile(request));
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