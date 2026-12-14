package com.talesphere.repository;

import com.talesphere.entity.StoryLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface StoryLikeRepository extends JpaRepository<StoryLike, Long> {
    long countByStoryTranslationId(Long storyTranslationId);
    boolean existsByUserIdAndStoryTranslationId(Long userId, Long storyTranslationId);
    @Transactional void deleteByUserIdAndStoryTranslationId(Long userId, Long storyTranslationId);
    @Transactional void deleteByUserId(Long userId);
    @Transactional void deleteByStoryTranslationId(Long storyTranslationId);
}
