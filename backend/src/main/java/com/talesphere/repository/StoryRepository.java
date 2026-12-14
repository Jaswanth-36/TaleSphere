package com.talesphere.repository;

import com.talesphere.entity.Story;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoryRepository extends JpaRepository<Story, Long> {
    long countByCoverUrl(String coverUrl);
    java.util.List<com.talesphere.entity.Story> findByCoverUrl(String coverUrl);
}
