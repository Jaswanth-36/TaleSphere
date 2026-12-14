package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name = "media_assets")
public class MediaAsset {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(length = 30) public String provider = "cloudinary";
    @Column(nullable = false) public String publicId;
    @Column(nullable = false, length = 500) public String secureUrl;
    @Column(length = 20) public String resourceType = "image";
    public long bytes;
    public int width;
    public int height;
    public Long uploadedBy;
    public Instant createdAt = Instant.now();
}
