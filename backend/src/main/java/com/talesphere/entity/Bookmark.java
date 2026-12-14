package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "bookmarks", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "contentType", "contentId"}))
public class Bookmark {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long userId;
    /** STORY, QUOTE or MEME (contentId refers to the language edition id) */
    @Column(nullable = false, length = 10) public String contentType;
    @Column(nullable = false) public Long contentId;
    public Instant createdAt = Instant.now();
}
