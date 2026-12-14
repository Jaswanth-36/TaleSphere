package com.talesphere.controller;

import com.talesphere.entity.StoryLike;
import com.talesphere.entity.StoryTranslation;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.StoryLikeRepository;
import com.talesphere.repository.StoryTranslationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/** Likes and previous/next navigation for a published story (signed-in readers). */
@RestController
@RequestMapping("/api/stories/{id}")
public class StoryExtrasController {
    private final StoryLikeRepository likes;
    private final StoryTranslationRepository stories;

    public StoryExtrasController(StoryLikeRepository likes, StoryTranslationRepository stories) {
        this.likes = likes;
        this.stories = stories;
    }

    private StoryTranslation published(Long id) {
        return stories.findById(id).filter(t -> "PUBLISHED".equals(t.status))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Story not found."));
    }

    private Map<String, Object> state(Long userId, Long id) {
        return Map.of("count", likes.countByStoryTranslationId(id),
                "liked", likes.existsByUserIdAndStoryTranslationId(userId, id));
    }

    @GetMapping("/like")
    public Map<String, Object> likeState(Authentication a, @PathVariable Long id) {
        published(id);
        return state((Long) a.getPrincipal(), id);
    }

    @PutMapping("/like")
    public Map<String, Object> like(Authentication a, @PathVariable Long id) {
        published(id);
        Long userId = (Long) a.getPrincipal();
        if (!likes.existsByUserIdAndStoryTranslationId(userId, id)) {
            StoryLike l = new StoryLike();
            l.userId = userId;
            l.storyTranslationId = id;
            likes.save(l);
        }
        return state(userId, id);
    }

    @DeleteMapping("/like")
    public Map<String, Object> unlike(Authentication a, @PathVariable Long id) {
        published(id);
        Long userId = (Long) a.getPrincipal();
        likes.deleteByUserIdAndStoryTranslationId(userId, id);
        return state(userId, id);
    }

    /** The published stories just before and after this one in the same language. */
    @GetMapping("/neighbors")
    public Map<String, Object> neighbors(@PathVariable Long id) {
        StoryTranslation t = published(id);
        Map<String, Object> m = new HashMap<>();
        stories.findFirstByLangAndStatusAndIdLessThanOrderByIdDesc(t.lang, "PUBLISHED", id)
                .ifPresent(x -> m.put("previous", Map.of("id", x.id, "title", x.title)));
        stories.findFirstByLangAndStatusAndIdGreaterThanOrderByIdAsc(t.lang, "PUBLISHED", id)
                .ifPresent(x -> m.put("next", Map.of("id", x.id, "title", x.title)));
        return m;
    }
}
