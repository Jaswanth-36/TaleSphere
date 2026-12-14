package com.talesphere.service;

import com.talesphere.entity.RefreshToken;
import com.talesphere.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/** Opaque refresh tokens. Only a SHA-256 hash is stored; tokens are rotated on every use. */
@Service
public class RefreshTokenService {
    private final RefreshTokenRepository repo;
    private final SecureRandom random = new SecureRandom();
    private final long days;

    public RefreshTokenService(RefreshTokenRepository repo, @Value("${app.jwt.refresh-days}") long days) {
        this.repo = repo; this.days = days;
    }

    public static String hash(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public String create(Long userId) {
        byte[] b = new byte[48];
        random.nextBytes(b);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        RefreshToken t = new RefreshToken();
        t.userId = userId; t.tokenHash = hash(raw); t.expiresAt = Instant.now().plus(Duration.ofDays(days));
        repo.save(t);
        return raw;
    }
}
