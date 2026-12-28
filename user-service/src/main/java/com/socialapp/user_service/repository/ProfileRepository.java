package com.socialapp.user_service.repository;

import com.socialapp.user_service.entity.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ProfileRepository extends JpaRepository<Profile, Long> {
    Optional<Profile> findByAuthUserId(Long authUserId);
    Optional<Profile> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByAuthUserId(Long authUserId);
}