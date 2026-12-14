package com.talesphere.repository;

import com.talesphere.entity.StoryTranslation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface StoryTranslationRepository extends JpaRepository<StoryTranslation, Long> {
    @Query("select t from StoryTranslation t where t.status = 'PUBLISHED' " +
           "and (:lang = '' or t.lang = :lang) and (:cat = '' or t.story.category = :cat) " +
           "and (:q = '' or lower(t.title) like lower(concat('%', :q, '%')) " +
           "or lower(t.body) like lower(concat('%', :q, '%')) or lower(t.tags) like lower(concat('%', :q, '%'))) " +
           "and t.wordCount between :minWords and :maxWords")
    Page<StoryTranslation> search(@Param("lang") String lang, @Param("cat") String cat, @Param("q") String q,
                                  @Param("minWords") int minWords, @Param("maxWords") int maxWords, Pageable p);

    @Query("select distinct t.story.category from StoryTranslation t where t.status = 'PUBLISHED' and t.lang = :lang")
    List<String> categories(@Param("lang") String lang);

    List<StoryTranslation> findByStoryIdAndStatus(Long storyId, String status);
    List<StoryTranslation> findTop3ByLangAndStoryCategoryAndStatusAndIdNot(String lang, String category, String status, Long id);
    Optional<StoryTranslation> findByStoryIdAndLang(Long storyId, String lang);
    Optional<StoryTranslation> findFirstByLangAndTitle(String lang, String title);
    Optional<StoryTranslation> findFirstByLangAndStatusAndIdLessThanOrderByIdDesc(String lang, String status, Long id);
    Optional<StoryTranslation> findFirstByLangAndStatusAndIdGreaterThanOrderByIdAsc(String lang, String status, Long id);
    long countByStoryId(Long storyId);
    List<StoryTranslation> findByStoryId(Long storyId);
    long countByStatus(String status);

    @Transactional @Modifying
    @Query("update StoryTranslation t set t.views = t.views + 1 where t.id = :id")
    void addView(@Param("id") Long id);
}
