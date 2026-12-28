package com.socialapp.user_service.service;

import com.socialapp.user_service.dto.CreateProfileRequest;
import com.socialapp.user_service.dto.ProfileResponse;
import com.socialapp.user_service.entity.Profile;
import com.socialapp.user_service.repository.FollowRepository;
import com.socialapp.user_service.repository.ProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProfileService {

    private final ProfileRepository profileRepository;
    private final FollowRepository followRepository;

    public ProfileService(ProfileRepository profileRepository, FollowRepository followRepository) {
        this.profileRepository = profileRepository;
        this.followRepository = followRepository;
    }

    public ProfileResponse createProfile(CreateProfileRequest request) {
        if (profileRepository.existsByAuthUserId(request.getAuthUserId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Profile already exists for this user");
        }
        String username = request.getUsername().trim();
        if (profileRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }
        Profile profile = new Profile();
        profile.setAuthUserId(request.getAuthUserId());
        profile.setUsername(username);
        profile.setBio(request.getBio());
        try {
            profileRepository.save(profile);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Profile or username already exists");
        }

        return toResponse(profile);
    }

    public ProfileResponse getByAuthUserId(Long authUserId) {
        Profile profile = profileRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
        return toResponse(profile);
    }

    public ProfileResponse getByUsername(String username) {
        Profile profile = profileRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
        return toResponse(profile);
    }

    private ProfileResponse toResponse(Profile profile) {
        ProfileResponse response = new ProfileResponse();
        response.setId(profile.getId());
        response.setAuthUserId(profile.getAuthUserId());
        response.setUsername(profile.getUsername());
        response.setBio(profile.getBio());
        response.setAvatarUrl(profile.getAvatarUrl());
        response.setFollowerCount(followRepository.countByFolloweeId(profile.getAuthUserId()));
        response.setFollowingCount(followRepository.countByFollowerId(profile.getAuthUserId()));
        return response;
    }
}
