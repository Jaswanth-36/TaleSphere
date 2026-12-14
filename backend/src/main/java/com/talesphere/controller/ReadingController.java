package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.ReadingProgress;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;

@RestController @RequestMapping("/api")
public class ReadingController {
    private final ReadingProgressRepository repo;
    private final StoryTranslationRepository stories;

    public ReadingController(ReadingProgressRepository repo, StoryTranslationRepository stories) { this.repo = repo; this.stories = stories; }

    @PostMapping("/reading-progress")
    public MessageResp save(Authentication a, @Valid @RequestBody ProgressReq r) {
        Long uid = (Long) a.getPrincipal();
        stories.findById(r.storyId()).filter(t -> "PUBLISHED".equals(t.status))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Story not found."));
        ReadingProgress p = repo.findByUserIdAndStoryTranslationId(uid, r.storyId()).orElseGet(() -> {
            ReadingProgress n = new ReadingProgress(); n.userId = uid; n.storyTranslationId = r.storyId(); return n;
        });
        p.progressPercent = r.progressPercent(); p.lastPosition = r.lastPosition(); p.updatedAt = Instant.now();
        repo.save(p);
        return new MessageResp("ok");
    }

    @GetMapping("/reading-progress/{storyId}")
    public ProgressDto one(Authentication a, @PathVariable Long storyId) {
        return repo.findByUserIdAndStoryTranslationId((Long) a.getPrincipal(), storyId)
                .map(p -> new ProgressDto(storyId, "", "", p.progressPercent, p.lastPosition, p.updatedAt))
                .orElse(new ProgressDto(storyId, "", "", 0, 0, null));
    }

    @GetMapping("/reading-history")
    public List<ProgressDto> history(Authentication a) {
        return repo.findTop20ByUserIdOrderByUpdatedAtDesc((Long) a.getPrincipal()).stream().map(p ->
                stories.findById(p.storyTranslationId).filter(t -> "PUBLISHED".equals(t.status))
                        .map(t -> new ProgressDto(t.id, t.title, t.lang, p.progressPercent, p.lastPosition, p.updatedAt)).orElse(null))
                .filter(x -> x != null).toList();
    }
}
