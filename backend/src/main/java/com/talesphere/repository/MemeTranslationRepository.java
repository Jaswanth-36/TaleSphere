package com.talesphere.repository;

import com.talesphere.entity.MemeTranslation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MemeTranslationRepository extends JpaRepository<MemeTranslation, Long> {
    @Query("select t from MemeTranslation t where t.status = 'PUBLISHED' " +
           "and (:lang = '' or t.lang = :lang) and (:cat = '' or t.meme.category = :cat) " +
           "and (:q = '' or lower(t.caption) like lower(concat('%', :q, '%')))")
    Page<MemeTranslation> search(@Param("lang") String lang, @Param("cat") String cat, @Param("q") String q, Pageable p);

    @Query("select distinct t.meme.category from MemeTranslation t where t.status = 'PUBLISHED' and t.lang = :lang")
    List<String> categories(@Param("lang") String lang);
    long countByMemeId(Long memeId);
    long countByStatus(String status);
}
