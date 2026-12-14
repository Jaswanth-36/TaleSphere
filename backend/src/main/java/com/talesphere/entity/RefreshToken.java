package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name = "refresh_tokens", indexes = @Index(columnList = "userId"))
public class RefreshToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long userId;
    @Column(nullable = false, unique = true, length = 64) public String tokenHash;
    public Instant expiresAt;
    public Instant revokedAt;
    @Column(length = 200) public String device;
    public Instant createdAt = Instant.now();
}
