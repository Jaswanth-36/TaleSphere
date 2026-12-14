package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name = "content_reports")
public class ContentReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long reporterId;
    @Column(nullable = false, length = 10) public String contentType;
    @Column(nullable = false) public Long contentId;
    @Column(nullable = false, length = 60) public String reason;
    @Column(length = 500) public String details;
    /** OPEN or RESOLVED. decision: ACCEPTED, DECLINED or SUGGESTION (older rows may hold DISMISSED / UNPUBLISHED). */
    @Column(nullable = false, length = 10) public String status = "OPEN";
    @Column(length = 20) public String decision;
    @Column(length = 500) public String note;
    /** Message shown to the person who reported (written by the admin). */
    @Column(length = 1000) public String feedback;
    /** Short snapshot of the reported item, so the reporter still sees what they reported if it is edited or removed. */
    @Column(length = 200) public String contentPreview;
    /** True once the reporter has opened the admin's answer (drives the unread badge). */
    public boolean reporterSeen = false;
    public Long reviewedBy;
    public Instant createdAt = Instant.now();
    public Instant reviewedAt;
}
