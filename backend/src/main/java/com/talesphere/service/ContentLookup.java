package com.talesphere.service;

import com.talesphere.exception.ApiException;
import com.talesphere.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Resolves a (type, edition id) reference for reports and moderation. */
@Service
public class ContentLookup {
    private final StoryTranslationRepository stories;
    private final QuoteTranslationRepository quotes;
    private final MemeTranslationRepository memes;

    public ContentLookup(StoryTranslationRepository s, QuoteTranslationRepository q, MemeTranslationRepository m) {
        this.stories = s; this.quotes = q; this.memes = m;
    }

    public boolean publishedExists(String type, Long id) {
        return switch (type) {
            case "STORY" -> stories.findById(id).filter(t -> "PUBLISHED".equals(t.status)).isPresent();
            case "QUOTE" -> quotes.findById(id).filter(t -> "PUBLISHED".equals(t.status)).isPresent();
            default -> memes.findById(id).filter(t -> "PUBLISHED".equals(t.status)).isPresent();
        };
    }

    /** True while the edition exists and is visible to readers. */
    public boolean isLive(String type, Long id) { return publishedExists(type, id); }

    public String preview(String type, Long id) {
        String s = switch (type) {
            case "STORY" -> stories.findById(id).map(t -> t.title).orElse("(deleted)");
            case "QUOTE" -> quotes.findById(id).map(t -> t.quoteText).orElse("(deleted)");
            default -> memes.findById(id).map(t -> t.caption).orElse("(deleted)");
        };
        return s.length() > 120 ? s.substring(0, 120) + "…" : s;
    }

    public void unpublish(String type, Long id) {
        switch (type) {
            case "STORY" -> stories.findById(id).ifPresent(t -> { t.status = "DRAFT"; stories.save(t); });
            case "QUOTE" -> quotes.findById(id).ifPresent(t -> { t.status = "DRAFT"; quotes.save(t); });
            case "MEME" -> memes.findById(id).ifPresent(t -> { t.status = "DRAFT"; memes.save(t); });
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown content type");
        }
    }
}
