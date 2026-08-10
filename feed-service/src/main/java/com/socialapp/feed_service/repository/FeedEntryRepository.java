package com.socialapp.feed_service.repository;

import com.socialapp.feed_service.entity.FeedEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FeedEntryRepository extends JpaRepository<FeedEntry, Long> {

    @Query("SELECT f FROM FeedEntry f WHERE f.ownerUserId = :ownerUserId " +
            "ORDER BY f.score DESC, f.id DESC")
    List<FeedEntry> findFirstPage(@Param("ownerUserId") Long ownerUserId, Pageable pageable);

    @Query("SELECT f FROM FeedEntry f WHERE f.ownerUserId = :ownerUserId " +
            "AND (f.score < :cursorScore OR (f.score = :cursorScore AND f.id < :cursorId)) " +
            "ORDER BY f.score DESC, f.id DESC")
    List<FeedEntry> findNextPage(@Param("ownerUserId") Long ownerUserId,
                                 @Param("cursorScore") Double cursorScore,
                                 @Param("cursorId") Long cursorId,
                                 Pageable pageable);

    List<FeedEntry> findByPostId(Long postId);

    void deleteByPostId(Long postId);
}