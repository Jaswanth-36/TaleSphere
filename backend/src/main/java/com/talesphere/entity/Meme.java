package com.talesphere.entity;

import jakarta.persistence.*;

@Entity @Table(name = "memes")
public class Meme {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 80) public String category;
    /** Cloudinary secure URL once the admin uploads an image; empty = caption-card meme. */
    public String imageUrl;
}
