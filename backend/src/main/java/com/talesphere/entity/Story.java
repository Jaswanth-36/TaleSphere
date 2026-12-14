package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Shared identity of a story; the language editions live in StoryTranslation. */
@Entity @Table(name = "stories")
public class Story {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 80) public String category;
    public String coverUrl;
    /** Visual filter applied to the cover image (one of FILTERS); null or "none" = original. */
    @Column(length = 20) public String coverFilter;
    public static final java.util.Set<String> FILTERS = java.util.Set.of(
            "none", "grayscale", "sepia", "warm", "cool", "vivid", "faded", "dramatic", "dream", "night",
            "vintage", "golden", "noir", "soft", "invert");
    public Instant createdAt = Instant.now();
}
