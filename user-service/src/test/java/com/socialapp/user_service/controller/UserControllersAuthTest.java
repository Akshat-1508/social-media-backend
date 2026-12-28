package com.socialapp.user_service.controller;

import com.socialapp.user_service.dto.CreateProfileRequest;
import com.socialapp.user_service.dto.ProfileResponse;
import com.socialapp.user_service.service.FollowService;
import com.socialapp.user_service.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllersAuthTest {

    @Mock
    private ProfileService profileService;
    @Mock
    private FollowService followService;

    @Test
    void profileCreate_mismatchedAuthUserId_throws403() {
        ProfileController controller = new ProfileController(profileService);
        CreateProfileRequest req = new CreateProfileRequest();
        req.setAuthUserId(99L);
        req.setUsername("impersonator");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.create(1L, req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(profileService);
    }

    @Test
    void profileCreate_omittedAuthUserId_usesAuthenticatedHeaderAndReturns201() {
        ProfileController controller = new ProfileController(profileService);
        CreateProfileRequest req = new CreateProfileRequest();
        req.setUsername("alice");
        ProfileResponse expected = new ProfileResponse();
        expected.setAuthUserId(7L);
        when(profileService.createProfile(req)).thenReturn(expected);

        ResponseEntity<ProfileResponse> response = controller.create(7L, req);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(7L, req.getAuthUserId());
        assertSame(expected, response.getBody());
    }

    @Test
    void followAndUnfollow_mismatchedFollowerId_throws403() {
        FollowController controller = new FollowController(followService);

        ResponseStatusException followEx = assertThrows(ResponseStatusException.class,
                () -> controller.follow(1L, 2L, 3L));
        assertEquals(HttpStatus.FORBIDDEN, followEx.getStatusCode());

        ResponseStatusException unfollowEx = assertThrows(ResponseStatusException.class,
                () -> controller.unfollow(1L, 2L, 3L));
        assertEquals(HttpStatus.FORBIDDEN, unfollowEx.getStatusCode());

        verifyNoInteractions(followService);
    }

    @Test
    void follow_omittedFollowerId_usesAuthenticatedHeader() {
        FollowController controller = new FollowController(followService);
        controller.follow(5L, null, 8L);
        verify(followService).follow(5L, 8L);
    }
}
