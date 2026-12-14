package com.talesphere.repository;

import com.talesphere.entity.ReadingProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface ReadingProgressRepository extends JpaRepository<ReadingProgress, Long> {
    Optional<ReadingProgress> findByUserIdAndStoryTranslationId(Long userId, Long storyTranslationId);
    List<ReadingProgress> findTop20ByUserIdOrderByUpdatedAtDesc(Long userId);
    long countByUserId(Long userId);
    @Transactional void deleteByUserId(Long userId);
    @Transactional void deleteByStoryTranslationId(Long storyTranslationId);
}
