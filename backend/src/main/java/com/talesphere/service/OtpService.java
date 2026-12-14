package com.talesphere.service;

import com.talesphere.entity.OtpVerification;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.OtpRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Service
public class OtpService {
    private final OtpRepository repo;
    private final PasswordEncoder encoder;
    private final EmailSender email;
    private final SecureRandom random = new SecureRandom();
    private final long expiryMin, cooldownSec;
    private final int maxAttempts;

    public OtpService(OtpRepository repo, PasswordEncoder encoder, EmailSender email,
                      @Value("${app.otp.expiry-minutes}") long expiryMin,
                      @Value("${app.otp.max-attempts}") int maxAttempts,
                      @Value("${app.otp.resend-cooldown-seconds}") long cooldownSec) {
        this.repo = repo; this.encoder = encoder; this.email = email;
        this.expiryMin = expiryMin; this.maxAttempts = maxAttempts; this.cooldownSec = cooldownSec;
    }

    /** Creates a new OTP, stores only its BCrypt hash and emails it. The OTP is never returned to the caller. */
    public void issue(String to, String purpose) {
        repo.findFirstByEmailAndPurposeOrderByIdDesc(to, purpose).ifPresent(last -> {
            if (Duration.between(last.createdAt, Instant.now()).getSeconds() < cooldownSec)
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Please wait a minute before requesting another OTP.");
        });
        String otp = String.format("%06d", random.nextInt(1_000_000));
        OtpVerification o = new OtpVerification();
        o.email = to; o.purpose = purpose; o.otpHash = encoder.encode(otp);
        o.expiresAt = Instant.now().plus(Duration.ofMinutes(expiryMin));
        repo.save(o);
        final Long otpId = o.id;
        // Sent in the background so sign-up / sign-in / confirm dialogs answer at once instead of waiting for SMTP.
        // If the email fails, the code is dropped so "Resend" works immediately (the reason is in the server log).
        SmtpEmailSender.MAIL_POOL.execute(() -> {
            try {
                email.sendOtp(to, purpose, otp, expiryMin);
            } catch (RuntimeException e) {
                try { repo.deleteById(otpId); } catch (RuntimeException ignored) { /* already gone */ }
            }
        });
    }

    /**
     * Runs in its own transaction that is kept even when this method throws. Without that, the caller's transaction
     * rolled back the "attempts + 1" write after every wrong code, so the attempt limit never took effect.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = ApiException.class)
    public void verify(String to, String purpose, String otp) {
        OtpVerification o = repo.findFirstByEmailAndPurposeOrderByIdDesc(to, purpose)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP."));
        if (o.consumed || Instant.now().isAfter(o.expiresAt) || o.attempts >= maxAttempts)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP. Please request a new one.");
        o.attempts++;
        if (!encoder.matches(otp, o.otpHash)) {
            repo.save(o);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP.");
        }
        o.consumed = true;
        repo.save(o);
    }
}
