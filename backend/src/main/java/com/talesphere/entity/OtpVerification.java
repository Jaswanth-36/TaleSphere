package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name = "otp_verifications", indexes = @Index(columnList = "email,purpose"))
public class OtpVerification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 190) public String email;
    /** REGISTER, RESET, REACTIVATE, DEACTIVATE or DELETE */
    @Column(nullable = false, length = 20) public String purpose;
    @Column(nullable = false) public String otpHash;
    public Instant expiresAt;
    public int attempts = 0;
    public boolean consumed = false;
    public Instant createdAt = Instant.now();
}
