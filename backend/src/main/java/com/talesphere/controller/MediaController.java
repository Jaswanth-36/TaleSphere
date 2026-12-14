package com.talesphere.controller;

import com.talesphere.dto.Dto.MediaDto;
import com.talesphere.entity.AuditLog;
import com.talesphere.entity.MediaAsset;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.AuditLogRepository;
import com.talesphere.repository.MediaAssetRepository;
import com.talesphere.repository.MemeRepository;
import com.talesphere.repository.StoryRepository;
import com.talesphere.service.MediaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

/** Media library (admin only, enforced by SecurityConfig). */
@RestController @RequestMapping("/api/admin/media")
public class MediaController {
    private final MediaService media;
    private final MediaAssetRepository repo;
    private final StoryRepository stories;
    private final MemeRepository memes;
    private final AuditLogRepository audit;

    public MediaController(MediaService media, MediaAssetRepository repo, StoryRepository stories, MemeRepository memes, AuditLogRepository audit) {
        this.media = media; this.repo = repo; this.stories = stories; this.memes = memes; this.audit = audit;
    }

    private MediaDto dto(MediaAsset m) {
        return new MediaDto(m.id, m.secureUrl, m.publicId, m.width, m.height, m.bytes,
                stories.countByCoverUrl(m.secureUrl) + memes.countByImageUrl(m.secureUrl));
    }

    @PostMapping(consumes = "multipart/form-data")
    public MediaDto upload(Authentication a, @RequestParam("file") MultipartFile file) {
        return dto(media.upload(file, (Long) a.getPrincipal()));
    }

    @GetMapping
    public List<MediaDto> list() { return repo.findTop100ByOrderByIdDesc().stream().map(this::dto).toList(); }

    /** Deletes an image. If a story or meme uses it, force=true is required and the image is removed from them too. */
    @DeleteMapping("/{id}")
    public java.util.Map<String, String> delete(Authentication a, @PathVariable Long id,
                                               @RequestParam(defaultValue = "false") boolean force) {
        MediaAsset m = repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Image not found."));
        long used = stories.countByCoverUrl(m.secureUrl) + memes.countByImageUrl(m.secureUrl);
        if (used > 0 && !force) throw new ApiException(HttpStatus.CONFLICT,
                "This image is used by " + used + " item(s). Change their image first, then delete it.");
        media.delete(m); // Cloudinary first: if this fails, stories and memes stay unchanged
        stories.findByCoverUrl(m.secureUrl).forEach(s -> { s.coverUrl = null; s.coverFilter = null; stories.save(s); });
        memes.findByImageUrl(m.secureUrl).forEach(x -> { x.imageUrl = null; memes.save(x); });
        AuditLog l = new AuditLog();
        l.actorId = (Long) a.getPrincipal(); l.action = "MEDIA_DELETE"; l.entityType = "MediaAsset"; l.entityId = id;
        audit.save(l);
        return java.util.Map.of("message", "Image deleted.");
    }
}
