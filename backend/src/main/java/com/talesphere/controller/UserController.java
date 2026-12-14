package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.User;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.RefreshTokenRepository;
import com.talesphere.repository.UserRepository;
import com.talesphere.service.AccountService;
import com.talesphere.service.AuthService;
import com.talesphere.service.EmailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController @RequestMapping("/api/users/me")
public class UserController {
    private final UserRepository users;
    private final AccountService accounts;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final EmailSender email;

    public UserController(UserRepository users, AccountService accounts, RefreshTokenRepository tokens,
                          PasswordEncoder encoder, EmailSender email) {
        this.users = users; this.accounts = accounts; this.tokens = tokens; this.encoder = encoder; this.email = email;
    }

    private User current(Authentication a) {
        return users.findById((Long) a.getPrincipal()).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
    }
    @GetMapping public UserInfo me(Authentication a) { return AuthService.info(current(a)); }

    @PutMapping public UserInfo update(Authentication a, @Valid @RequestBody ProfileReq r) {
        User u = current(a);
        if (r.name() != null) {
            if (r.name().trim().length() < 3) throw new ApiException(HttpStatus.BAD_REQUEST, "Name must be at least 3 characters.");
            u.name = r.name().trim();
        }
        if (r.bio() != null) u.bio = r.bio().isBlank() ? null : r.bio().trim();
        if (r.phone() != null) u.phone = r.phone().isBlank() ? null : r.phone().trim();
        if (r.preferredLanguage() != null) u.preferredLanguage = r.preferredLanguage();
        if (r.interfaceLanguage() != null) u.interfaceLanguage = r.interfaceLanguage();
        if (r.theme() != null) u.theme = r.theme();
        if (r.fontSize() != null) u.fontSize = r.fontSize();
        if (r.emailNotifications() != null) u.emailNotifications = r.emailNotifications();
        return AuthService.info(users.save(u));
    }

    /** Change password while signed in: the current password must match, every device is signed out afterwards. */
    @PostMapping("/password")
    public MessageResp changePassword(Authentication a, @Valid @RequestBody ChangePasswordReq r) {
        User u = current(a);
        if (!encoder.matches(r.currentPassword(), u.passwordHash))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Your current password is not correct.");
        if (encoder.matches(r.newPassword(), u.passwordHash))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a password different from the current one.");
        u.passwordHash = encoder.encode(r.newPassword());
        users.save(u);
        tokens.revokeAll(u.id, Instant.now());
        email.sendNotice(u.email, "Your TaleSphere password was changed", "Password changed",
                "The password of your TaleSphere account was just changed. If this was not you, reset your password straight away.");
        return new MessageResp("Password changed. Please sign in again with your new password.");
    }

    @PostMapping("/deactivate-request")
    public MessageResp deactivateRequest(Authentication a) {
        accounts.requestDeactivation(current(a));
        return new MessageResp("We sent a confirmation code to your email.");
    }

    @PostMapping("/deactivate")
    public MessageResp deactivate(Authentication a, @Valid @RequestBody DeleteAccountReq r) {
        accounts.deactivate(current(a), r.otp());
        return new MessageResp("Your account has been deactivated. Sign in within the retention period to reactivate it.");
    }

    @PostMapping("/logout-all")
    public MessageResp logoutAll(Authentication a) {
        tokens.revokeAll((Long) a.getPrincipal(), Instant.now());
        return new MessageResp("Signed out of all devices.");
    }

    @PostMapping("/delete-request")
    public MessageResp deleteRequest(Authentication a) {
        accounts.requestDeletion(current(a));
        return new MessageResp("We sent a confirmation code to your email.");
    }

    @DeleteMapping
    public MessageResp delete(Authentication a, @Valid @RequestBody DeleteAccountReq r) {
        accounts.delete(current(a), r.otp());
        return new MessageResp("Your account and personal data have been deleted.");
    }
}
