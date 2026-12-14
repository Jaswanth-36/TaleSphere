package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.Bookmark;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/bookmarks")
public class BookmarkController {
    private final BookmarkRepository repo;
    private final StoryTranslationRepository stories;
    private final QuoteTranslationRepository quotes;
    private final MemeTranslationRepository memes;

    public BookmarkController(BookmarkRepository repo, StoryTranslationRepository s, QuoteTranslationRepository q, MemeTranslationRepository m) {
        this.repo = repo; this.stories = s; this.quotes = q; this.memes = m;
    }

    private BookmarkDto dto(Bookmark b) {
        String label = "", lang = "";
        switch (b.contentType) {
            case "STORY" -> { var t = stories.findById(b.contentId); if (t.isPresent()) { label = t.get().title; lang = t.get().lang; } }
            case "QUOTE" -> { var t = quotes.findById(b.contentId); if (t.isPresent()) { label = t.get().quoteText; lang = t.get().lang; } }
            default -> { var t = memes.findById(b.contentId); if (t.isPresent()) { label = t.get().caption; lang = t.get().lang; } }
        }
        return new BookmarkDto(b.id, b.contentType, b.contentId, label, lang);
    }

    @GetMapping
    public List<BookmarkDto> mine(Authentication a) {
        return repo.findByUserIdOrderByCreatedAtDesc((Long) a.getPrincipal()).stream().map(this::dto).toList();
    }

    @PostMapping
    public BookmarkDto add(Authentication a, @Valid @RequestBody BookmarkReq r) {
        Long uid = (Long) a.getPrincipal();
        boolean exists = switch (r.contentType()) {
            case "STORY" -> stories.findById(r.contentId()).filter(t -> "PUBLISHED".equals(t.status)).isPresent();
            case "QUOTE" -> quotes.findById(r.contentId()).filter(t -> "PUBLISHED".equals(t.status)).isPresent();
            default -> memes.findById(r.contentId()).filter(t -> "PUBLISHED".equals(t.status)).isPresent();
        };
        if (!exists) throw new ApiException(HttpStatus.NOT_FOUND, "Content not found.");
        Bookmark b = repo.findByUserIdAndContentTypeAndContentId(uid, r.contentType(), r.contentId()).orElseGet(() -> {
            Bookmark n = new Bookmark(); n.userId = uid; n.contentType = r.contentType(); n.contentId = r.contentId();
            return repo.save(n);
        });
        return dto(b);
    }

    @DeleteMapping("/{id}")
    public void remove(Authentication a, @PathVariable Long id) {
        Bookmark b = repo.findById(id).filter(x -> x.userId.equals(a.getPrincipal()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Bookmark not found."));
        repo.delete(b);
    }
}
