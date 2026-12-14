package com.talesphere.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name = "audit_logs")
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long actorId;
    @Column(length = 40) public String action;
    @Column(length = 40) public String entityType;
    public Long entityId;
    public Instant at = Instant.now();
}
