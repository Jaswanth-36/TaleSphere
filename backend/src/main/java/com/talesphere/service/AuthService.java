package com.talesphere.service;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.RefreshToken;
import com.talesphere.entity.User;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.RefreshTokenRepository;
import com.talesphere.repository.UserRepository;
import com.talesphere.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final OtpService otp;
    private final JwtService jwt;
    private final RefreshTokenService refresh;
    private final RefreshTokenRepository refreshRepo;
    private final EmailSender notifier;

    public AuthService(UserRepository users, PasswordEncoder encoder, OtpService otp, JwtService jwt,
                       RefreshTokenService refresh, RefreshTokenRepository refreshRepo, EmailSender notifier) {
        this.users = users; this.encoder = encoder; this.otp = otp; this.jwt = jwt;
        this.refresh = refresh; this.refreshRepo = refreshRepo; this.notifier = notifier;
    }

    public static UserInfo info(User u) {
        return new UserInfo(u.id, u.name, u.email, u.role, u.preferredLanguage, u.interfaceLanguage,
                u.theme, u.fontSize, u.emailNotifications, u.bio, u.phone, u.createdAt, u.lastLoginAt);
    }

    private AuthResp issue(User u) { return new AuthResp(jwt.create(u.id, u.role), refresh.create(u.id), info(u)); }

    @Transactional
    public MessageResp register(RegisterReq r) {
        String email = r.email().trim().toLowerCase();
        if (r.name().trim().length() < 3)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Name must be at least 3 characters.");
        User u = users.findByEmail(email).orElseGet(User::new);
        if ("ACTIVE".equals(u.status) || "DEACTIVATED".equals(u.status))
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        u.name = r.name().trim(); u.email = email; u.passwordHash = encoder.encode(r.password()); u.status = "PENDING";
        users.save(u);
        otp.issue(email, "REGISTER");
        return new MessageResp("We sent a verification code to your email.");
    }

    @Transactional
    public AuthResp verifyRegistration(OtpReq r) {
        String email = r.email().trim().toLowerCase();
        User u = users.findByEmail(email).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP."));
        otp.verify(email, "REGISTER", r.otp());
        u.status = "ACTIVE";
        users.save(u);
        return issue(u);
    }

    public AuthResp login(LoginReq r) {
        User u = users.findByEmail(r.email().trim().toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        if (!encoder.matches(r.password(), u.passwordHash))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        if ("DEACTIVATED".equals(u.status)) {
            String msg = "Account deactivated. We emailed a code so you can reactivate it.";
            try {
                otp.issue(u.email, "REACTIVATE");
            } catch (ApiException e) {
                // 429 = a code was sent a moment ago, so the message above is still true.
                // Anything else (e.g. 503) means no email left the server, so do not claim one did.
                if (e.status != HttpStatus.TOO_MANY_REQUESTS)
                    msg = "Account deactivated. We could not email the reactivation code just now. Tap \"Resend\" to try again.";
            }
            throw new ApiException(HttpStatus.FORBIDDEN, msg);
        }
        if (!"ACTIVE".equals(u.status))
            throw new ApiException(HttpStatus.FORBIDDEN, "Account is not active. Verify your email first.");
        u.lastLoginAt = Instant.now();
        users.save(u);
        return issue(u);
    }

    @Transactional
    public AuthResp reactivate(OtpReq r) {
        String email = r.email().trim().toLowerCase();
        User u = users.findByEmail(email).filter(x -> "DEACTIVATED".equals(x.status))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP."));
        otp.verify(email, "REACTIVATE", r.otp());
        u.status = "ACTIVE"; u.deactivatedAt = null; u.lastLoginAt = Instant.now();
        users.save(u);
        notifier.sendNotice(u.email, "Your TaleSphere account is active again", "Welcome back",
                "Your TaleSphere account has been reactivated. If this was not you, reset your password straight away.");
        return issue(u);
    }

    /** Rotates the refresh token. Re-using a revoked token is treated as theft: every session is revoked. */
    @Transactional
    public AuthResp refresh(String raw) {
        RefreshToken t = refreshRepo.findByTokenHash(RefreshTokenService.hash(raw))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please sign in again."));
        if (t.revokedAt != null) {
            refreshRepo.revokeAll(t.userId, Instant.now());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please sign in again.");
        }
        if (Instant.now().isAfter(t.expiresAt)) throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please sign in again.");
        User u = users.findById(t.userId).filter(x -> "ACTIVE".equals(x.status))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please sign in again."));
        t.revokedAt = Instant.now();
        refreshRepo.save(t);
        return issue(u);
    }

    public MessageResp logout(String raw) {
        refreshRepo.findByTokenHash(RefreshTokenService.hash(raw)).ifPresent(t -> {
            if (t.revokedAt == null) { t.revokedAt = Instant.now(); refreshRepo.save(t); }
        });
        return new MessageResp("Signed out.");
    }

    public MessageResp resend(EmailReq r) {
        String purpose = switch (r.purpose() == null ? "" : r.purpose()) {
            case "RESET" -> "RESET";
            case "REACTIVATE" -> "REACTIVATE";
            default -> "REGISTER";
        };
        String email = r.email().trim().toLowerCase();
        users.findByEmail(email).ifPresent(u -> {
            boolean ok = switch (purpose) {
                case "REGISTER" -> "PENDING".equals(u.status);
                case "REACTIVATE" -> "DEACTIVATED".equals(u.status);
                default -> "ACTIVE".equals(u.status);
            };
            if (ok) otp.issue(email, purpose);
        });
        return new MessageResp("If the account exists, a new code has been sent.");
    }

    public MessageResp forgot(EmailReq r) {
        String email = r.email().trim().toLowerCase();
        users.findByEmail(email).filter(u -> "ACTIVE".equals(u.status)).ifPresent(u -> otp.issue(email, "RESET"));
        return new MessageResp("If the account exists, a reset code has been sent.");
    }

    @Transactional
    public MessageResp reset(ResetReq r) {
        String email = r.email().trim().toLowerCase();
        User u = users.findByEmail(email).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP."));
        otp.verify(email, "RESET", r.otp());
        u.passwordHash = encoder.encode(r.newPassword());
        users.save(u);
        refreshRepo.revokeAll(u.id, Instant.now()); // a password reset signs out every device
        return new MessageResp("Password updated. You can sign in now.");
    }
}
