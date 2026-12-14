
package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.entity.*;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

/**
 * Editorial workspace.
 * Every route requires ROLE_ADMIN (SecurityConfig).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StoryRepository storyRepo;
    private final QuoteRepository quoteRepo;
    private final MemeRepository memeRepo;
    private final StoryTranslationRepository stories;
    private final QuoteTranslationRepository quotes;
    private final MemeTranslationRepository memes;
    private final UserRepository users;
    private final AuditLogRepository audit;
    private final BookmarkRepository bookmarks;
    private final ReadingProgressRepository progress;
    private final RefreshTokenRepository tokens;
    private final ContentReportRepository reports;
    private final MediaAssetRepository media;
    private final int minWords;
    private final StoryLikeRepository likes;

    public AdminController(
            StoryRepository storyRepo,
            QuoteRepository quoteRepo,
            MemeRepository memeRepo,
            StoryTranslationRepository stories,
            QuoteTranslationRepository quotes,
            MemeTranslationRepository memes,
            UserRepository users,
            AuditLogRepository audit,
            BookmarkRepository bookmarks,
            ReadingProgressRepository progress,
            RefreshTokenRepository tokens,
            ContentReportRepository reports,
            MediaAssetRepository media,
            @Value("${app.story.min-words}") int minWords,
            StoryLikeRepository likes) {

        this.likes = likes;

        this.storyRepo = storyRepo;
        this.quoteRepo = quoteRepo;
        this.memeRepo = memeRepo;
        this.stories = stories;
        this.quotes = quotes;
        this.memes = memes;
        this.users = users;
        this.audit = audit;
        this.bookmarks = bookmarks;
        this.progress = progress;
        this.tokens = tokens;
        this.reports = reports;
        this.media = media;
        this.minWords = minWords;
    }

    // ---------------- Common methods ----------------

    private void log(Authentication a, String action, String type, Long id) {
        AuditLog l = new AuditLog();
        l.actorId = (Long) a.getPrincipal();
        l.action = action;
        l.entityType = type;
        l.entityId = id;
        audit.save(l);
    }

    private static int words(String s) {
        return s == null || s.isBlank()
                ? 0
                : s.trim().split("\\s+").length;
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Not found.");
    }

    /** Only known filter names are stored; anything else (or "none") means the original image. */
    private static String normFilter(String f) {
        String v = f == null ? "" : f.trim().toLowerCase();
        return Story.FILTERS.contains(v) && !"none".equals(v) ? v : null;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void checkPublishable(StoryTranslation t) {

        if (words(t.body) < minWords) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "A story needs at least " + minWords
                            + " words to be published (currently "
                            + words(t.body) + ")."
            );
        }

        if (t.moral == null || t.moral.isBlank()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "A moral/lesson is required before publishing."
            );
        }
    }

    // ---------------- Dashboard ----------------

    @GetMapping("/analytics")
    public Map<String, Object> analytics() {

        Map<String, Object> m = new LinkedHashMap<>();

        m.put("usersActive", users.countByStatus("ACTIVE"));
        m.put("usersDeactivated", users.countByStatus("DEACTIVATED"));
        m.put("usersPending", users.countByStatus("PENDING"));
        m.put("usersNew7d", users.countByCreatedAtAfter(Instant.now().minus(java.time.Duration.ofDays(7))));
        m.put("openReports", reports.countByStatus("OPEN"));
        m.put("resolvedReports", reports.countByStatus("RESOLVED"));
        m.put("bookmarksTotal", bookmarks.count());
        m.put("mediaAssets", media.count());

        for (String st : List.of("PUBLISHED", "DRAFT", "ARCHIVED")) {

            m.put("stories" + st, stories.countByStatus(st));
            m.put("quotes" + st, quotes.countByStatus(st));
            m.put("memes" + st, memes.countByStatus(st));
        }

        stories.findAll(
                PageRequest.of(
                        0,
                        5,
                        Sort.by(Sort.Direction.DESC, "views")
                )
        ).forEach(t ->
                m.put(
                        "topViewed#" + t.id,
                        t.title + " (" + t.views + ")"
                )
        );

        return m;
    }

    @GetMapping("/content/{type}")
    public List<AdminItem> list(@PathVariable String type) {

        return switch (type) {

            case "stories" ->
                    stories.findAll().stream()
                            .map(t -> new AdminItem(
                                    t.id,
                                    type,
                                    t.lang,
                                    t.story.category,
                                    t.title,
                                    t.status
                            )).toList();

            case "quotes" ->
                    quotes.findAll().stream()
                            .map(t -> new AdminItem(
                                    t.id,
                                    type,
                                    t.lang,
                                    t.quote.category,
                                    t.quoteText,
                                    t.status
                            )).toList();

            case "memes" ->
                    memes.findAll().stream()
                            .map(t -> new AdminItem(
                                    t.id,
                                    type,
                                    t.lang,
                                    t.meme.category,
                                    t.caption,
                                    t.status
                            )).toList();

            default ->
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "type must be stories, quotes or memes"
                    );
        };
    }

    // ---------------- Stories ----------------

    private AdminStory toAdmin(StoryTranslation t) {

        return new AdminStory(
                t.id,
                t.story.id,
                t.lang,
                t.story.category,
                t.title,
                t.description,
                t.body,
                t.moral,
                t.tags,
                t.story.coverUrl,
                t.story.coverFilter,
                t.wordCount,
                t.status
        );
    }

    @GetMapping("/stories/edition/{id}")
    public AdminStory getStory(@PathVariable Long id) {

        return toAdmin(
                stories.findById(id)
                        .orElseThrow(AdminController::notFound)
        );
    }

    @Transactional
    @PostMapping("/stories")
    public AdminItem createStory(
            Authentication a,
            @Valid @RequestBody StoryAdminReq r) {

        if (r.category() == null || r.category().isBlank()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "category is required"
            );
        }

        Story s = new Story();
        s.category = r.category().trim();

        // FIXED: Java Record accessor must use parentheses
        s.coverUrl = blankToNull(r.coverUrl());
        s.coverFilter = normFilter(r.coverFilter());

        storyRepo.save(s);

        return saveEdition(
                a,
                s,
                r,
                new StoryTranslation()
        );
    }

    /** Which languages a story already has, so the editor can offer "edit" or "write new". */
    @GetMapping("/stories/{storyId}/editions")
    public List<EditionRef> editions(@PathVariable Long storyId) {
        return stories.findByStoryId(storyId).stream()
                .map(t -> new EditionRef(t.id, t.lang)).toList();
    }

    /**
     * Create an edition for a new language of an existing story.
     */
    @Transactional
    @PostMapping("/stories/{storyId}/translations")
    public AdminItem addEdition(
            Authentication a,
            @PathVariable Long storyId,
            @Valid @RequestBody StoryAdminReq r) {

        Story s = storyRepo.findById(storyId)
                .orElseThrow(AdminController::notFound);

        if (stories.findByStoryIdAndLang(storyId, r.lang()).isPresent()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "This story already has an edition in that language. Edit it instead."
            );
        }

        if (r.coverUrl() != null && !r.coverUrl().isBlank()) {
            s.coverUrl = r.coverUrl().trim();
        }
        if (r.coverFilter() != null) {
            s.coverFilter = normFilter(r.coverFilter());
        }

        return saveEdition(
                a,
                s,
                r,
                new StoryTranslation()
        );
    }

    @Transactional
    @PutMapping("/stories/edition/{id}")
    public AdminItem updateStory(
            Authentication a,
            @PathVariable Long id,
            @Valid @RequestBody StoryAdminReq r) {

        StoryTranslation t = stories.findById(id)
                .orElseThrow(AdminController::notFound);

        if (r.category() != null && !r.category().isBlank()) {
            t.story.category = r.category().trim();
        }

        t.story.coverUrl = blankToNull(r.coverUrl());
        t.story.coverFilter = normFilter(r.coverFilter());

        storyRepo.save(t.story);

        String keepStatus = t.status;

        AdminItem item = saveEdition(
                a,
                t.story,
                r,
                t
        );

        // Keep published status only if publishing rules still pass.
        if ("PUBLISHED".equals(keepStatus)) {

            checkPublishable(t);

            t.status = "PUBLISHED";
            stories.save(t);

            return new AdminItem(
                    t.id,
                    "stories",
                    t.lang,
                    t.story.category,
                    t.title,
                    t.status
            );
        }

        return item;
    }

    private AdminItem saveEdition(
            Authentication a,
            Story s,
            StoryAdminReq r,
            StoryTranslation t) {

        if (t.id == null) {
            t.status = "DRAFT";
        }

        t.story = s;
        t.lang = r.lang();
        t.title = r.title().trim();
        t.description = r.description();
        t.body = r.body();
        t.moral = r.moral();
        t.tags = r.tags();
        t.wordCount = words(r.body());

        stories.save(t);

        log(
                a,
                "SAVE_DRAFT",
                "STORY_EDITION",
                t.id
        );

        return new AdminItem(
                t.id,
                "stories",
                t.lang,
                s.category,
                t.title,
                t.status
        );
    }

    // ---------------- Quotes ----------------

    @GetMapping("/quotes/edition/{id}")
    public AdminQuote getQuote(@PathVariable Long id) {

        QuoteTranslation t = quotes.findById(id)
                .orElseThrow(AdminController::notFound);

        return new AdminQuote(
                t.id,
                t.lang,
                t.quote.category,
                t.quoteText,
                t.attribution,
                t.status
        );
    }

    @Transactional
    @PostMapping("/quotes")
    public AdminItem createQuote(
            Authentication a,
            @Valid @RequestBody QuoteAdminReq r) {

        Quote q = new Quote();
        q.category = r.category().trim();

        quoteRepo.save(q);

        return saveQuote(
                a,
                q,
                r,
                new QuoteTranslation()
        );
    }

    @Transactional
    @PutMapping("/quotes/edition/{id}")
    public AdminItem updateQuote(
            Authentication a,
            @PathVariable Long id,
            @Valid @RequestBody QuoteAdminReq r) {

        QuoteTranslation t = quotes.findById(id)
                .orElseThrow(AdminController::notFound);

        t.quote.category = r.category().trim();

        quoteRepo.save(t.quote);

        return saveQuote(
                a,
                t.quote,
                r,
                t
        );
    }

    private AdminItem saveQuote(
            Authentication a,
            Quote q,
            QuoteAdminReq r,
            QuoteTranslation t) {

        t.quote = q;
        t.lang = r.lang();
        t.quoteText = r.text().trim();

        t.attribution =
                (r.attribution() == null || r.attribution().isBlank())
                        ? "Original (TaleSphere)"
                        : r.attribution().trim();

        quotes.save(t);

        log(
                a,
                "SAVE_DRAFT",
                "QUOTE_EDITION",
                t.id
        );

        return new AdminItem(
                t.id,
                "quotes",
                t.lang,
                q.category,
                t.quoteText,
                t.status
        );
    }

    // ---------------- Memes ----------------

    @GetMapping("/memes/edition/{id}")
    public AdminMeme getMeme(@PathVariable Long id) {

        MemeTranslation t = memes.findById(id)
                .orElseThrow(AdminController::notFound);

        return new AdminMeme(
                t.id,
                t.lang,
                t.meme.category,
                t.caption,
                t.altText,
                t.tags,
                t.meme.imageUrl,
                t.status
        );
    }

    @Transactional
    @PostMapping("/memes")
    public AdminItem createMeme(
            Authentication a,
            @Valid @RequestBody MemeAdminReq r) {

        Meme m = new Meme();
        m.category = r.category().trim();
        m.imageUrl = blankToNull(r.imageUrl());

        memeRepo.save(m);

        return saveMeme(
                a,
                m,
                r,
                new MemeTranslation()
        );
    }

    @Transactional
    @PutMapping("/memes/edition/{id}")
    public AdminItem updateMeme(
            Authentication a,
            @PathVariable Long id,
            @Valid @RequestBody MemeAdminReq r) {

        MemeTranslation t = memes.findById(id)
                .orElseThrow(AdminController::notFound);

        t.meme.category = r.category().trim();
        t.meme.imageUrl = blankToNull(r.imageUrl());

        memeRepo.save(t.meme);

        return saveMeme(
                a,
                t.meme,
                r,
                t
        );
    }

    private AdminItem saveMeme(
            Authentication a,
            Meme m,
            MemeAdminReq r,
            MemeTranslation t) {

        t.meme = m;
        t.lang = r.lang();
        t.caption = r.caption().trim();
        t.altText = r.altText();
        t.tags = r.tags();

        memes.save(t);

        log(
                a,
                "SAVE_DRAFT",
                "MEME_EDITION",
                t.id
        );

        return new AdminItem(
                t.id,
                "memes",
                t.lang,
                m.category,
                t.caption,
                t.status
        );
    }

    // ---------------- Publish / Archive / Delete ----------------

    @Transactional
    @PostMapping("/{type}/{id}/status")
    public AdminItem setStatus(
            Authentication a,
            @PathVariable String type,
            @PathVariable Long id,
            @RequestParam String value) {

        if (!List.of("PUBLISHED", "DRAFT", "ARCHIVED").contains(value)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "value must be PUBLISHED, DRAFT or ARCHIVED"
            );
        }

        switch (type) {

            case "stories" -> {

                StoryTranslation t = stories.findById(id)
                        .orElseThrow(AdminController::notFound);

                if (value.equals("PUBLISHED")) {
                    checkPublishable(t);
                }

                t.status = value;
                stories.save(t);

                log(a, value, "STORY_EDITION", id);

                return new AdminItem(
                        id,
                        type,
                        t.lang,
                        t.story.category,
                        t.title,
                        value
                );
            }

            case "quotes" -> {

                QuoteTranslation t = quotes.findById(id)
                        .orElseThrow(AdminController::notFound);

                t.status = value;
                quotes.save(t);

                log(a, value, "QUOTE_EDITION", id);

                return new AdminItem(
                        id,
                        type,
                        t.lang,
                        t.quote.category,
                        t.quoteText,
                        value
                );
            }

            case "memes" -> {

                MemeTranslation t = memes.findById(id)
                        .orElseThrow(AdminController::notFound);

                t.status = value;
                memes.save(t);

                log(a, value, "MEME_EDITION", id);

                return new AdminItem(
                        id,
                        type,
                        t.lang,
                        t.meme.category,
                        t.caption,
                        value
                );
            }

            default -> throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "type must be stories, quotes or memes"
            );
        }
    }

    /**
     * Deletes one language edition and its parent record
     * when it was the last edition.
     */
    @Transactional
    @DeleteMapping("/{type}/{id}")
    public MessageResp delete(
            Authentication a,
            @PathVariable String type,
            @PathVariable Long id) {

        switch (type) {

            case "stories" -> {

                StoryTranslation t = stories.findById(id)
                        .orElseThrow(AdminController::notFound);

                Story parent = t.story;

                bookmarks.deleteByContentTypeAndContentId("STORY", id);
                progress.deleteByStoryTranslationId(id);
                likes.deleteByStoryTranslationId(id);

                stories.delete(t);
                stories.flush();

                if (stories.countByStoryId(parent.id) == 0) {
                    storyRepo.delete(parent);
                }

                log(a, "DELETE", "STORY_EDITION", id);
            }

            case "quotes" -> {

                QuoteTranslation t = quotes.findById(id)
                        .orElseThrow(AdminController::notFound);

                Quote parent = t.quote;

                bookmarks.deleteByContentTypeAndContentId("QUOTE", id);

                quotes.delete(t);
                quotes.flush();

                if (quotes.countByQuoteId(parent.id) == 0) {
                    quoteRepo.delete(parent);
                }

                log(a, "DELETE", "QUOTE_EDITION", id);
            }

            case "memes" -> {

                MemeTranslation t = memes.findById(id)
                        .orElseThrow(AdminController::notFound);

                Meme parent = t.meme;

                bookmarks.deleteByContentTypeAndContentId("MEME", id);

                memes.delete(t);
                memes.flush();

                if (memes.countByMemeId(parent.id) == 0) {
                    memeRepo.delete(parent);
                }

                log(a, "DELETE", "MEME_EDITION", id);
            }

            default -> throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "type must be stories, quotes or memes"
            );
        }

        return new MessageResp("Deleted.");
    }

    // ---------------- Users and Audit ----------------

    @GetMapping("/users")
    public PageResp<AdminUserDto> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String role,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int joinedDays,
            @RequestParam(defaultValue = "false") boolean inactive) {

        Sort order = switch (sort) {
            case "oldest" -> Sort.by("id");
            case "name" -> Sort.by("name").and(Sort.by("id"));
            case "lastLogin" -> Sort.by(Sort.Direction.DESC, "lastLoginAt");
            default -> Sort.by(Sort.Direction.DESC, "id");
        };
        Instant now = Instant.now();
        Instant joinedAfter = joinedDays > 0 ? now.minus(java.time.Duration.ofDays(Math.min(joinedDays, 3650))) : Instant.EPOCH;
        var p = users.search(q.trim(), status.trim(), role.trim(), joinedAfter,
                inactive, now.minus(java.time.Duration.ofDays(30)),
                PageRequest.of(Math.max(0, page), 25, order));
        return new PageResp<>(p.getContent().stream().map(AdminController::userRow).toList(),
                p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }

    private static AdminUserDto userRow(User u) {
        return new AdminUserDto(u.id, u.name, u.email, u.role, u.status, u.createdAt, u.lastLoginAt);
    }

    @Transactional
    @PostMapping("/users/{id}/status")
    public AdminUserDto setUserStatus(
            Authentication a,
            @PathVariable Long id,
            @RequestParam String value) {

        User u = users.findById(id)
                .orElseThrow(AdminController::notFound);

        if ("ROLE_ADMIN".equals(u.role)) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Administrator accounts cannot be changed here."
            );
        }

        if (!List.of("ACTIVE", "DEACTIVATED").contains(value)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "value must be ACTIVE or DEACTIVATED"
            );
        }

        if ("PENDING".equals(u.status)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "This account has not verified its email yet."
            );
        }

        u.status = value;

        u.deactivatedAt = "DEACTIVATED".equals(value)
                ? Instant.now()
                : null;

        users.save(u);

        if ("DEACTIVATED".equals(value)) {
            tokens.revokeAll(u.id, Instant.now());
        }

        log(a, "USER_" + value, "USER", id);

        return userRow(u);
    }

    @GetMapping("/audit")
    public List<AuditDto> auditLog() {

        return audit.findTop100ByOrderByIdDesc()
                .stream()
                .map(l -> new AuditDto(
                        l.id,
                        l.actorId,
                        l.action,
                        l.entityType,
                        l.entityId,
                        l.at
                ))
                .toList();
    }
}
