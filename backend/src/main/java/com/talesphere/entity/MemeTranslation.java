package com.talesphere.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "meme_translations", uniqueConstraints = @UniqueConstraint(columnNames = {"meme_id", "lang"}))
public class MemeTranslation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "meme_id") public Meme meme;
    @Column(nullable = false, length = 5) public String lang;
    @Column(nullable = false, length = 600) public String caption;
    @Column(length = 400) public String altText;
    @Column(length = 300) public String tags;
    @Column(nullable = false, length = 12) public String status = "DRAFT";
}
