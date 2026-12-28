package com.socialapp.user_service.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateProfileRequest {
    // Optional: if provided, must match the authenticated X-User-Id header
    private Long authUserId;

    @NotBlank
    private String username;

    private String bio;

    public Long getAuthUserId() { return authUserId; }
    public void setAuthUserId(Long authUserId) { this.authUserId = authUserId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
