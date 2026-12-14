package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.ContentReport;
import com.talesphere.entity.User;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.*;
import com.talesphere.entity.AuditLog;
import com.talesphere.service.AccountService;
import com.talesphere.service.ReportService;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;

/** Everything an administrator can see about one account. Every route requires ROLE_ADMIN (SecurityConfig). */
@RestController @RequestMapping("/api/admin/users")
public class AdminUserController {
    private final UserRepository users;
    private final BookmarkRepository bookmarks;
    private final ReadingProgressRepository progress;
    private final RefreshTokenRepository tokens;
    private final ContentReportRepository reports;
    private final ReportService reportService;
    private final AccountService accounts;
    private final AuditLogRepository audit;

    public AdminUserController(UserRepository users, BookmarkRepository bookmarks, ReadingProgressRepository progress,
                               RefreshTokenRepository tokens, ContentReportRepository reports, ReportService reportService,
                               AccountService accounts, AuditLogRepository audit) {
        this.users = users; this.bookmarks = bookmarks; this.progress = progress; this.tokens = tokens;
        this.reports = reports; this.reportService = reportService; this.accounts = accounts; this.audit = audit;
    }

    /** Permanently deletes a reader account. The admin must send the account e-mail as confirmation. */
    @DeleteMapping("/{id}")
    public MessageResp delete(Authentication a, @PathVariable Long id, @RequestParam String confirmEmail) {
        User u = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        if (id.equals(a.getPrincipal())) throw new ApiException(HttpStatus.FORBIDDEN, "You cannot delete your own account here.");
        if (!u.email.equalsIgnoreCase(confirmEmail.trim()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "The e-mail you typed does not match this account.");
        accounts.adminDelete(u);
        AuditLog l = new AuditLog(); l.actorId = (Long) a.getPrincipal(); l.action = "USER_DELETED"; l.entityType = "USER"; l.entityId = id;
        audit.save(l);
        return new MessageResp("Account deleted.");
    }

    @GetMapping("/{id}")
    public AdminUserDetail detail(@PathVariable Long id) {
        User u = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        List<ReportDto> recent = reports.findTop10ByReporterIdOrderByIdDesc(id).stream().map(reportService::adminDto).toList();
        long accepted = reports.countByReporterIdAndDecision(id, "ACCEPTED") + reports.countByReporterIdAndDecision(id, "UNPUBLISHED");
        long declined = reports.countByReporterIdAndDecision(id, "DECLINED") + reports.countByReporterIdAndDecision(id, "DISMISSED");
        return new AdminUserDetail(u.id, u.name, u.email, u.phone, u.bio, u.role, u.status, u.preferredLanguage,
                u.interfaceLanguage, u.theme, u.fontSize, u.emailNotifications, u.createdAt, u.lastLoginAt, u.deactivatedAt,
                bookmarks.countByUserId(id), progress.countByUserId(id),
                tokens.countByUserIdAndRevokedAtIsNullAndExpiresAtAfter(id, Instant.now()),
                reports.countByReporterId(id), accepted, declined, recent);
    }
}
