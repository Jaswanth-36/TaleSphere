package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** Admin moderation queue. Every route requires ROLE_ADMIN (SecurityConfig). */
@RestController @RequestMapping("/api/admin/reports")
public class ModerationController {
    private final ReportService reports;
    public ModerationController(ReportService reports) { this.reports = reports; }

    /** status = OPEN (default), RESOLVED or ALL */
    @GetMapping
    public List<ReportDto> list(@RequestParam(defaultValue = "OPEN") String status) { return reports.list(status); }

    @PostMapping("/{id}/resolve")
    public ReportDto resolve(Authentication a, @PathVariable Long id, @Valid @RequestBody ResolveReq r) {
        return reports.resolve((Long) a.getPrincipal(), id, r);
    }
}
