package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** One row per user and story edition; updatedAt doubles as "last read" for the reading history. */
@Entity
@Table(name = "reading_progress", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "storyTranslationId"}))
public class ReadingProgress {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long userId;
    @Column(nullable = false) public Long storyTranslationId;
    public int progressPercent;
    public int lastPosition;
    public Instant updatedAt = Instant.now();
}
