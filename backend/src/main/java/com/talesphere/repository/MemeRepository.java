package com.talesphere.repository;

import com.talesphere.entity.Meme;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemeRepository extends JpaRepository<Meme, Long> {
    long countByImageUrl(String imageUrl);
    java.util.List<com.talesphere.entity.Meme> findByImageUrl(String imageUrl);
}
