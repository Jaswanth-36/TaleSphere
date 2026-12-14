package com.talesphere.repository;

import com.talesphere.entity.QuoteTranslation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface QuoteTranslationRepository extends JpaRepository<QuoteTranslation, Long> {
    @Query("select t from QuoteTranslation t where t.status = 'PUBLISHED' " +
           "and (:lang = '' or t.lang = :lang) and (:cat = '' or t.quote.category = :cat) " +
           "and (:q = '' or lower(t.quoteText) like lower(concat('%', :q, '%')))")
    Page<QuoteTranslation> search(@Param("lang") String lang, @Param("cat") String cat, @Param("q") String q, Pageable p);

    @Query("select distinct t.quote.category from QuoteTranslation t where t.status = 'PUBLISHED' and t.lang = :lang")
    List<String> categories(@Param("lang") String lang);
    long countByQuoteId(Long quoteId);
    long countByStatus(String status);
}
