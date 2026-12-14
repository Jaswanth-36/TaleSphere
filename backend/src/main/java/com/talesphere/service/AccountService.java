package com.talesphere.service;

import com.talesphere.entity.User;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.Instant;

@Service
public class AccountService {
    private final UserRepository users;
    private final OtpService otp;
    private final RefreshTokenRepository tokens;
    private final BookmarkRepository bookmarks;
    private final ReadingProgressRepository progress;
    private final StoryLikeRepository likes;
    private final ContentReportRepository reports;
    private final OtpRepository otps;
    private final EmailSender email;

    public AccountService(UserRepository users, OtpService otp, RefreshTokenRepository tokens, BookmarkRepository bookmarks,
                          ReadingProgressRepository progress, ContentReportRepository reports, OtpRepository otps,
                          EmailSender email, StoryLikeRepository likes) {
        this.likes = likes;
        this.users = users; this.otp = otp; this.tokens = tokens; this.bookmarks = bookmarks;
        this.progress = progress; this.reports = reports; this.otps = otps; this.email = email;
    }

    /** Step 1 of deactivation: email a confirmation code. */
    public void requestDeactivation(User u) {
        if ("ROLE_ADMIN".equals(u.role))
            throw new ApiException(HttpStatus.FORBIDDEN, "Administrator accounts cannot be deactivated here.");
        otp.issue(u.email, "DEACTIVATE");
    }

    /** Step 2: deactivate once the emailed code is confirmed. */
    @Transactional
    public void deactivate(User u, String code) {
        if ("ROLE_ADMIN".equals(u.role))
            throw new ApiException(HttpStatus.FORBIDDEN, "Administrator accounts cannot be deactivated here.");
        otp.verify(u.email, "DEACTIVATE", code);
        // Work on the stored row, not on a detached copy, so a double click or a second tab cannot overwrite newer data.
        User fresh = users.findById(u.id).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
        if (!"ACTIVE".equals(fresh.status))
            throw new ApiException(HttpStatus.CONFLICT, "This account is already deactivated.");
        fresh.status = "DEACTIVATED"; fresh.deactivatedAt = Instant.now();
        users.save(fresh);
        tokens.revokeAll(fresh.id, Instant.now());
        String to = fresh.email;
        afterCommit(() -> email.sendNotice(to, "Your TaleSphere account was deactivated", "Account deactivated",
                "Your TaleSphere account has been deactivated. Sign in within 30 days and enter the code we email you to reactivate it; "
                + "after that your account and data are deleted permanently."));
    }

    public void requestDeletion(User u) {
        if ("ROLE_ADMIN".equals(u.role)) throw new ApiException(HttpStatus.FORBIDDEN, "Administrator accounts cannot be deleted here.");
        otp.issue(u.email, "DELETE");
    }

    /** Permanent deletion after recent OTP re-verification. */
    @Transactional
    public void delete(User u, String code) {
        if ("ROLE_ADMIN".equals(u.role)) throw new ApiException(HttpStatus.FORBIDDEN, "Administrator accounts cannot be deleted here.");
        otp.verify(u.email, "DELETE", code);
        String to = u.email;
        purge(u);
        afterCommit(() -> email.sendNotice(to, "Your TaleSphere account was deleted", "Account deleted",
                "Your TaleSphere account, library and reading history have been permanently deleted. We are sorry to see you go."));
    }

    /** Permanent removal by an administrator (no OTP: the admin is authenticated and confirmed the account e-mail). */
    @Transactional
    public void adminDelete(User u) {
        if ("ROLE_ADMIN".equals(u.role)) throw new ApiException(HttpStatus.FORBIDDEN, "Administrator accounts cannot be deleted here.");
        String to = u.email;
        purge(u);
        afterCommit(() -> email.sendNotice(to, "Your TaleSphere account was removed", "Account removed",
                "Your TaleSphere account and personal data were removed by a TaleSphere administrator. "
                + "If you think this was a mistake, please contact us."));
    }

    /** Removes personal data. Reports are kept but anonymised (needed for moderation records). */
    @Transactional
    public void purge(User u) {
        tokens.revokeAll(u.id, Instant.now());
        tokens.deleteByUserId(u.id);
        bookmarks.deleteByUserId(u.id);
        progress.deleteByUserId(u.id);
        likes.deleteByUserId(u.id);
        reports.anonymizeReporter(u.id);
        otps.deleteByEmail(u.email);
        users.deleteById(u.id);
    }

    /** Sends only once the database change is committed, so nobody is told about something that was rolled back. */
    private static void afterCommit(Runnable r) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { r.run(); }
            });
        } else {
            r.run();
        }
    }
}
