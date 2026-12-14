package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "story_translations",
       uniqueConstraints = @UniqueConstraint(columnNames = {"story_id", "lang"}),
       indexes = {@Index(columnList = "lang,status")})
public class StoryTranslation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "story_id") public Story story;
    @Column(nullable = false, length = 5) public String lang;
    @Column(nullable = false, length = 200) public String title;
    @Column(length = 400) public String description;
    @Column(columnDefinition = "LONGTEXT") public String body;
    @Column(length = 400) public String moral;
    public int wordCount;
    @Column(length = 300) public String tags;
    /** DRAFT, PUBLISHED, ARCHIVED */
    @Column(nullable = false, length = 12) public String status = "DRAFT";
    public long views = 0;
    public Instant createdAt = Instant.now();
}
