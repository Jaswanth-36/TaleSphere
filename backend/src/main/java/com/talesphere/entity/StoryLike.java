package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** One reader's like on one story language edition. */
@Entity
@Table(name = "story_likes", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "storyTranslationId"}),
       indexes = @Index(columnList = "storyTranslationId"))
public class StoryLike {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long userId;
    @Column(nullable = false) public Long storyTranslationId;
    public Instant createdAt = Instant.now();
}
