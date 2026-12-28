package com.socialapp.user_service.service;

import com.socialapp.user_service.dto.CreateProfileRequest;
import com.socialapp.user_service.dto.ProfileResponse;
import com.socialapp.user_service.entity.Profile;
import com.socialapp.user_service.repository.FollowRepository;
import com.socialapp.user_service.repository.ProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private FollowRepository followRepository;

    @InjectMocks
    private ProfileService profileService;

    @Test
    void createProfile_validRequest_trimsUsernameAndReturnsCounts() {
        CreateProfileRequest req = new CreateProfileRequest();
        req.setAuthUserId(10L);
        req.setUsername("  alice  ");
        req.setBio("Hello world");

        when(profileRepository.existsByAuthUserId(10L)).thenReturn(false);
        when(profileRepository.existsByUsername("alice")).thenReturn(false);
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> {
            Profile p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });
        when(followRepository.countByFolloweeId(10L)).thenReturn(3L);
        when(followRepository.countByFollowerId(10L)).thenReturn(5L);

        ProfileResponse response = profileService.createProfile(req);

        assertEquals(1L, response.getId());
        assertEquals(10L, response.getAuthUserId());
        assertEquals("alice", response.getUsername());
        assertEquals(3L, response.getFollowerCount());
        assertEquals(5L, response.getFollowingCount());
    }

    @Test
    void createProfile_duplicateAuthUserId_throws409() {
        CreateProfileRequest req = new CreateProfileRequest();
        req.setAuthUserId(10L);
        req.setUsername("alice");

        when(profileRepository.existsByAuthUserId(10L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> profileService.createProfile(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(profileRepository, never()).save(any());
    }

    @Test
    void createProfile_takenUsername_throws409() {
        CreateProfileRequest req = new CreateProfileRequest();
        req.setAuthUserId(10L);
        req.setUsername("alice");

        when(profileRepository.existsByAuthUserId(10L)).thenReturn(false);
        when(profileRepository.existsByUsername("alice")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> profileService.createProfile(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(profileRepository, never()).save(any());
    }

    @Test
    void createProfile_constraintRace_throws409() {
        CreateProfileRequest req = new CreateProfileRequest();
        req.setAuthUserId(10L);
        req.setUsername("alice");

        when(profileRepository.existsByAuthUserId(10L)).thenReturn(false);
        when(profileRepository.existsByUsername("alice")).thenReturn(false);
        when(profileRepository.save(any(Profile.class))).thenThrow(new DataIntegrityViolationException("dup"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> profileService.createProfile(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void getByUsername_missing_throws404() {
        when(profileRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> profileService.getByUsername("nobody"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
