package com.socialapp.user_service.repository;

import com.socialapp.user_service.entity.Follow;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FollowRepository extends JpaRepository<Follow, Follow.FollowId> {
    boolean existsByFollowerIdAndFolloweeId(Long followerId, Long followeeId);
    void deleteByFollowerIdAndFolloweeId(Long followerId, Long followeeId);
    List<Follow> findByFollowerId(Long followerId);   // who this user follows
    List<Follow> findByFolloweeId(Long followeeId);   // this user's followers
    long countByFolloweeId(Long followeeId);           // follower count
    long countByFollowerId(Long followerId);            // following count

}