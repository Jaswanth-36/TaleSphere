package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/** Reports filed by the signed-in user and the answers they receive. */
@RestController @RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reports;
    public ReportController(ReportService reports) { this.reports = reports; }

    private static Long uid(Authentication a) { return (Long) a.getPrincipal(); }

    @PostMapping
    public MessageResp report(Authentication a, @Valid @RequestBody ReportReq r) { return reports.file(uid(a), r); }

    @GetMapping("/mine")
    public List<MyReportDto> mine(Authentication a) { return reports.mine(uid(a)); }

    @GetMapping("/mine/unread-count")
    public Map<String, Long> unread(Authentication a) { return Map.of("count", reports.unread(uid(a))); }

    @PostMapping("/mine/seen")
    public MessageResp seen(Authentication a) { reports.markSeen(uid(a)); return new MessageResp("OK"); }
}
