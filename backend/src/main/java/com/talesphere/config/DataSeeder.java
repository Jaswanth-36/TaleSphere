package com.talesphere.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.talesphere.entity.*;
import com.talesphere.repository.*;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.ArrayList;
import java.util.List;

/** Loads the 40 stories / 40 quotes / 40 memes from seed/talesphere_content_all.json on an empty database. */
@Component
public class DataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private final StoryRepository storyRepo;
    private final StoryTranslationRepository stories;
    private final QuoteTranslationRepository quotes;
    private final MemeTranslationRepository memes;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final EntityManager em;
    private final TransactionTemplate tx;
    private final boolean publish;
    private final String adminEmail, adminPassword;

    public DataSeeder(StoryRepository storyRepo, StoryTranslationRepository stories, QuoteTranslationRepository quotes,
                      MemeTranslationRepository memes, UserRepository users, PasswordEncoder encoder, EntityManager em,
                      TransactionTemplate tx, @Value("${app.seed.publish}") boolean publish,
                      @Value("${app.admin.email}") String adminEmail, @Value("${app.admin.password}") String adminPassword) {
        this.storyRepo = storyRepo; this.stories = stories; this.quotes = quotes; this.memes = memes; this.users = users;
        this.encoder = encoder; this.em = em; this.tx = tx; this.publish = publish;
        this.adminEmail = adminEmail; this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) throws Exception {
        seedAdmin();
        JsonNode root = new ObjectMapper().readTree(new ClassPathResource("seed/talesphere_content_all.json").getInputStream());
        if (stories.count() > 0) { backfillCovers(root); return; }
        String status = publish ? "PUBLISHED" : "DRAFT";
        tx.executeWithoutResult(s -> {
            for (JsonNode n : root.get("stories")) {
                Story st = new Story(); st.category = n.get("category").asText(); st.coverUrl = coverFor(n); storyRepo.save(st);
                StoryTranslation t = new StoryTranslation();
                t.story = st; t.lang = n.get("lang").asText(); t.title = n.get("title").asText();
                t.description = n.get("description").asText(); t.body = n.get("body").asText(); t.moral = n.get("moral").asText();
                t.wordCount = n.get("word_count").asInt(); t.tags = join(n.get("tags")); t.status = status;
                stories.save(t);
            }
            for (JsonNode n : root.get("quotes")) {
                Quote q = new Quote(); q.category = n.get("category").asText(); em.persist(q);
                QuoteTranslation t = new QuoteTranslation(); t.quote = q; t.lang = n.get("lang").asText();
                t.quoteText = n.get("text").asText(); t.attribution = n.get("attribution").asText(); t.status = status;
                quotes.save(t);
            }
            for (JsonNode n : root.get("memes")) {
                Meme m = new Meme(); m.category = n.get("category").asText(); em.persist(m);
                MemeTranslation t = new MemeTranslation(); t.meme = m; t.lang = n.get("lang").asText();
                t.caption = n.get("caption").asText(); t.altText = n.get("alt_text").asText(); t.tags = join(n.get("tags")); t.status = status;
                memes.save(t);
            }
        });
        log.info("Seeded 40 stories, 40 quotes and 40 memes (status {}).", status);
    }

    /** Cover illustration shipped with the frontend (frontend/public/covers/S01.svg ...). */
    private static String coverFor(JsonNode n) { return "/covers/" + n.get("id").asText() + ".svg"; }

    /** Existing databases: give seeded stories that have no cover the matching illustration. Admin-chosen covers are never touched. */
    private void backfillCovers(JsonNode root) {
        tx.executeWithoutResult(s -> {
            int n = 0;
            for (JsonNode node : root.get("stories")) {
                var t = stories.findFirstByLangAndTitle(node.get("lang").asText(), node.get("title").asText());
                if (t.isPresent() && (t.get().story.coverUrl == null || t.get().story.coverUrl.isBlank())) {
                    t.get().story.coverUrl = coverFor(node); storyRepo.save(t.get().story); n++;
                }
            }
            if (n > 0) log.info("Added cover images to {} existing stories.", n);
        });
    }

    private static String join(JsonNode arr) {
        List<String> l = new ArrayList<>();
        arr.forEach(x -> l.add(x.asText()));
        return String.join(",", l);
    }

    private void seedAdmin() {
        if (adminEmail.isBlank() || adminPassword.isBlank() || users.findByEmail(adminEmail.toLowerCase()).isPresent()) return;
        User u = new User(); u.name = "TaleSphere Admin"; u.email = adminEmail.toLowerCase();
        u.passwordHash = encoder.encode(adminPassword); u.role = "ROLE_ADMIN"; u.status = "ACTIVE";
        users.save(u);
        log.info("Admin account created for {}", u.email);
    }
}
