package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.*;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Arrays;
import java.util.List;

/** Public, read-only endpoints. They only ever return PUBLISHED language editions. */
@RestController @RequestMapping("/api")
public class ContentController {
    private final StoryTranslationRepository stories;
    private final QuoteTranslationRepository quotes;
    private final MemeTranslationRepository memes;

    public ContentController(StoryTranslationRepository s, QuoteTranslationRepository q, MemeTranslationRepository m) {
        this.stories = s; this.quotes = q; this.memes = m;
    }

    static List<String> tags(String t) {
        return (t == null || t.isBlank()) ? List.of() : Arrays.stream(t.split(",")).map(String::trim).toList();
    }
    static int minutes(int words) { return Math.max(1, (int) Math.ceil(words / 200.0)); }

    private Pageable pageable(String sort, int page, int size) {
        Sort s = switch (sort) {
            case "views" -> Sort.by(Sort.Direction.DESC, "views");
            case "title" -> Sort.by("title");
            case "oldest" -> Sort.by("id");
            default -> Sort.by(Sort.Direction.DESC, "id");
        };
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), s);
    }
    /** Quotes and memes: newest first unless "oldest" is asked for. */
    private Pageable simple(String sort, int page, int size) {
        Sort.Direction d = "oldest".equals(sort) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by(d, "id"));
    }

    static StoryCard card(StoryTranslation t) {
        return new StoryCard(t.id, t.story.id, t.lang, t.story.category, t.title, t.description,
                t.wordCount, minutes(t.wordCount), tags(t.tags), t.views, t.story.coverUrl, t.story.coverFilter);
    }

    @GetMapping("/stories")
    public PageResp<StoryCard> listStories(@RequestParam(defaultValue = "") String language,
                                           @RequestParam(defaultValue = "") String category,
                                           @RequestParam(defaultValue = "") String q,
                                           @RequestParam(defaultValue = "newest") String sort,
                                           @RequestParam(defaultValue = "") String length,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "12") int size) {
        // Reading length by word count: short (up to 250), medium (251-600), long (over 600).
        int min = switch (length) { case "medium" -> 251; case "long" -> 601; default -> 0; };
        int max = switch (length) { case "short" -> 250; case "medium" -> 600; default -> Integer.MAX_VALUE; };
        Page<StoryTranslation> p = stories.search(language, category, q.trim(), min, max, pageable(sort, page, size));
        return new PageResp<>(p.map(ContentController::card).getContent(), p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }

    @GetMapping("/stories/{id}")
    public StoryDetail story(@PathVariable Long id) {
        StoryTranslation t = stories.findById(id).filter(x -> "PUBLISHED".equals(x.status))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Story not found."));
        stories.addView(id);
        List<EditionRef> others = stories.findByStoryIdAndStatus(t.story.id, "PUBLISHED").stream()
                .filter(x -> !x.id.equals(id)).map(x -> new EditionRef(x.id, x.lang)).toList();
        List<StoryCard> related = stories.findTop3ByLangAndStoryCategoryAndStatusAndIdNot(t.lang, t.story.category, "PUBLISHED", id)
                .stream().map(ContentController::card).toList();
        return new StoryDetail(t.id, t.story.id, t.lang, t.story.category, t.title, t.description, t.body, t.moral,
                t.wordCount, minutes(t.wordCount), tags(t.tags), t.views + 1, others, related, t.story.coverUrl, t.story.coverFilter);
    }

    @GetMapping("/quotes")
    public PageResp<QuoteDto> listQuotes(@RequestParam(defaultValue = "") String language,
                                         @RequestParam(defaultValue = "") String category,
                                         @RequestParam(defaultValue = "") String q,
                                         @RequestParam(defaultValue = "newest") String sort,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        Page<QuoteTranslation> p = quotes.search(language, category, q.trim(), simple(sort, page, size));
        List<QuoteDto> items = p.getContent().stream()
                .map(t -> new QuoteDto(t.id, t.lang, t.quote.category, t.quoteText, t.attribution)).toList();
        return new PageResp<>(items, p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }

    @GetMapping("/memes")
    public PageResp<MemeDto> listMemes(@RequestParam(defaultValue = "") String language,
                                       @RequestParam(defaultValue = "") String category,
                                       @RequestParam(defaultValue = "") String q,
                                       @RequestParam(defaultValue = "newest") String sort,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "12") int size) {
        Page<MemeTranslation> p = memes.search(language, category, q.trim(), simple(sort, page, size));
        List<MemeDto> items = p.getContent().stream().map(t -> new MemeDto(t.id, t.lang, t.meme.category,
                t.caption, t.altText, t.meme.imageUrl, tags(t.tags))).toList();
        return new PageResp<>(items, p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }

    @GetMapping("/categories")
    public List<String> categories(@RequestParam String type, @RequestParam String language) {
        return switch (type) {
            case "stories" -> stories.categories(language);
            case "quotes" -> quotes.categories(language);
            case "memes" -> memes.categories(language);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "type must be stories, quotes or memes");
        };
    }
}
