package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 100) public String name;
    @Column(nullable = false, unique = true, length = 190) public String email;
    @Column(nullable = false) public String passwordHash;
    /** ROLE_USER or ROLE_ADMIN */
    @Column(nullable = false, length = 20) public String role = "ROLE_USER";
    /** PENDING (OTP not verified), ACTIVE, DEACTIVATED */
    @Column(nullable = false, length = 20) public String status = "PENDING";
    @Column(length = 5) public String preferredLanguage = "en";
    @Column(length = 5) public String interfaceLanguage = "en";
    @Column(length = 10) public String theme = "light";
    public int fontSize = 19;
    public boolean emailNotifications = true;
    @Column(length = 300) public String bio;
    @Column(length = 20) public String phone;
    public Instant lastLoginAt;
    public Instant deactivatedAt;
    public Instant createdAt = Instant.now();
}
