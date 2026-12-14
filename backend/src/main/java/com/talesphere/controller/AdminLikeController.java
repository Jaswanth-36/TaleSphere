package com.talesphere.controller;

import com.talesphere.entity.StoryLike;
import com.talesphere.entity.StoryTranslation;
import com.talesphere.entity.User;
import com.talesphere.repository.StoryLikeRepository;
import com.talesphere.repository.StoryTranslationRepository;
import com.talesphere.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Who liked which story (admin only, enforced by SecurityConfig). Newest first. */
@RestController
@RequestMapping("/api/admin/likes")
public class AdminLikeController {
    public record LikeRow(Long id, Long storyId, String title, String lang, Long userId, String name, String email, Instant likedAt) {}

    private final StoryLikeRepository likes;
    private final StoryTranslationRepository stories;
    private final UserRepository users;

    public AdminLikeController(StoryLikeRepository likes, StoryTranslationRepository stories, UserRepository users) {
        this.likes = likes;
        this.stories = stories;
        this.users = users;
    }

    @GetMapping
    public List<LikeRow> list() {
        List<StoryLike> all = likes.findAll(Sort.by(Sort.Direction.DESC, "id"));
        Map<Long, StoryTranslation> s = stories.findAllById(all.stream().map(l -> l.storyTranslationId).distinct().toList())
                .stream().collect(Collectors.toMap(x -> x.id, Function.identity()));
        Map<Long, User> u = users.findAllById(all.stream().map(l -> l.userId).distinct().toList())
                .stream().collect(Collectors.toMap(x -> x.id, Function.identity()));
        return all.stream()
                .filter(l -> s.containsKey(l.storyTranslationId) && u.containsKey(l.userId))
                .map(l -> new LikeRow(l.id, l.storyTranslationId, s.get(l.storyTranslationId).title, s.get(l.storyTranslationId).lang,
                        l.userId, u.get(l.userId).name, u.get(l.userId).email, l.createdAt))
                .toList();
    }
}
