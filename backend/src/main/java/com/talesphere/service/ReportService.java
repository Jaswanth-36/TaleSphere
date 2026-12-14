package com.talesphere.service;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.AuditLog;
import com.talesphere.entity.ContentReport;
import com.talesphere.entity.User;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.AuditLogRepository;
import com.talesphere.repository.ContentReportRepository;
import com.talesphere.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.Instant;
import java.util.List;

/** Report life cycle: a user files a report, an admin accepts, declines or answers with a suggestion, the user reads the answer. */
@Service
public class ReportService {
    private final ContentReportRepository repo;
    private final ContentLookup lookup;
    private final UserRepository users;
    private final AuditLogRepository audit;
    private final EmailSender email;

    public ReportService(ContentReportRepository repo, ContentLookup lookup, UserRepository users,
                         AuditLogRepository audit, EmailSender email) {
        this.repo = repo; this.lookup = lookup; this.users = users; this.audit = audit; this.email = email;
    }

    // ---------- reporter side ----------

    @Transactional
    public MessageResp file(Long uid, ReportReq r) {
        if (!lookup.publishedExists(r.contentType(), r.contentId()))
            throw new ApiException(HttpStatus.NOT_FOUND, "Content not found.");
        if (repo.existsByReporterIdAndContentTypeAndContentIdAndStatus(uid, r.contentType(), r.contentId(), "OPEN"))
            return new MessageResp("You already reported this. Thank you, our team will review it.");
        ContentReport c = new ContentReport();
        c.reporterId = uid; c.contentType = r.contentType(); c.contentId = r.contentId();
        c.reason = r.reason().trim(); c.details = r.details() == null || r.details().isBlank() ? null : r.details().trim();
        c.contentPreview = lookup.preview(r.contentType(), r.contentId());
        repo.save(c);
        return new MessageResp("Thank you. Our team will review this content and you will see the answer under Profile > My reports.");
    }

    public List<MyReportDto> mine(Long uid) {
        return repo.findByReporterIdOrderByIdDesc(uid).stream().map(this::mineDto).toList();
    }

    public long unread(Long uid) { return repo.countByReporterIdAndStatusAndReporterSeenFalse(uid, "RESOLVED"); }

    @Transactional
    public void markSeen(Long uid) { repo.markSeen(uid); }

    private MyReportDto mineDto(ContentReport c) {
        return new MyReportDto(c.id, c.contentType, c.contentId, c.reason, c.details, c.status, normalise(c.decision), c.feedback,
                snapshot(c), "RESOLVED".equals(c.status) && !c.reporterSeen, c.createdAt, c.reviewedAt);
    }

    // ---------- admin side ----------

    public List<ReportDto> list(String status) {
        List<ContentReport> rows = switch (status == null ? "OPEN" : status) {
            case "ALL" -> repo.findAllByOrderByIdDesc();
            case "RESOLVED" -> repo.findByStatusOrderByIdDesc("RESOLVED");
            default -> repo.findByStatusOrderByIdDesc("OPEN");
        };
        return rows.stream().map(this::adminDto).toList();
    }

    public ReportDto adminDto(ContentReport c) {
        User who = c.reporterId == null ? null : users.findById(c.reporterId).orElse(null);
        String preview = lookup.preview(c.contentType, c.contentId);
        if ("(deleted)".equals(preview) && c.contentPreview != null) preview = c.contentPreview + " (removed)";
        return new ReportDto(c.id, c.contentType, c.contentId, c.reason, c.details, c.status, normalise(c.decision), c.feedback,
                preview, lookup.isLive(c.contentType, c.contentId), c.reporterId,
                who == null ? "Deleted user" : who.name, who == null ? null : who.email, c.reviewedBy, c.createdAt, c.reviewedAt);
    }

    @Transactional
    public ReportDto resolve(Long adminId, Long id, ResolveReq r) {
        ContentReport c = repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Report not found."));
        if (!"OPEN".equals(c.status)) throw new ApiException(HttpStatus.CONFLICT, "This report was already answered.");
        String feedback = r.feedback() == null ? "" : r.feedback().trim();
        if (!"ACCEPTED".equals(r.decision()) && feedback.isEmpty())
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please write a short message for the reporter.");
        boolean takeDown = "ACCEPTED".equals(r.decision()) && !Boolean.FALSE.equals(r.takeDown());
        if (takeDown) lookup.unpublish(c.contentType, c.contentId);
        if (feedback.isEmpty()) feedback = "Thank you. We reviewed your report and took action on this content.";

        c.status = "RESOLVED"; c.decision = r.decision(); c.feedback = feedback; c.note = takeDown ? "TAKEN_DOWN" : null;
        c.reviewedBy = adminId; c.reviewedAt = Instant.now(); c.reporterSeen = false;
        repo.save(c);

        AuditLog l = new AuditLog(); l.actorId = adminId; l.action = "REPORT_" + r.decision();
        l.entityType = c.contentType + "_EDITION"; l.entityId = c.contentId;
        audit.save(l);

        notifyReporter(c, takeDown);
        return adminDto(c);
    }

    /** Email the reporter once the decision is committed (only if they allow email notifications). */
    private void notifyReporter(ContentReport c, boolean takeDown) {
        if (c.reporterId == null) return;
        User u = users.findById(c.reporterId).orElse(null);
        if (u == null || !u.emailNotifications) return;
        String heading = switch (c.decision) {
            case "ACCEPTED" -> "Your report was accepted";
            case "DECLINED" -> "Your report was reviewed";
            default -> "A reply to your report";
        };
        String msg = "About: " + (c.contentPreview == null ? "the content you reported" : "\"" + c.contentPreview + "\"")
                + "\n\n" + c.feedback + (takeDown ? "\n\nThe content has been removed from TaleSphere." : "");
        String to = u.email;
        Runnable send = () -> email.sendNotice(to, "TaleSphere: " + heading, heading, msg);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { send.run(); }
            });
        } else send.run();
    }

    private static String snapshotOr(String a, String b) { return a == null ? b : a; }

    private String snapshot(ContentReport c) {
        String live = lookup.preview(c.contentType, c.contentId);
        return "(deleted)".equals(live) ? snapshotOr(c.contentPreview, live) : live;
    }

    /** Older rows used DISMISSED / UNPUBLISHED. */
    private static String normalise(String d) {
        if (d == null) return null;
        return switch (d) { case "DISMISSED" -> "DECLINED"; case "UNPUBLISHED" -> "ACCEPTED"; default -> d; };
    }
}
