package com.talesphere.repository;

import com.talesphere.entity.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {
    List<Bookmark> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserId(Long userId);
    @Transactional void deleteByUserId(Long userId);
    @Transactional void deleteByContentTypeAndContentId(String contentType, Long contentId);
    Optional<Bookmark> findByUserIdAndContentTypeAndContentId(Long userId, String type, Long contentId);
}
