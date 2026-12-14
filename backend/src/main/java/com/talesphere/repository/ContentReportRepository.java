package com.talesphere.repository;

import com.talesphere.entity.ContentReport;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface ContentReportRepository extends JpaRepository<ContentReport, Long> {
    List<ContentReport> findByStatusOrderByIdDesc(String status);
    List<ContentReport> findAllByOrderByIdDesc();
    List<ContentReport> findByReporterIdOrderByIdDesc(Long reporterId);
    List<ContentReport> findTop10ByReporterIdOrderByIdDesc(Long reporterId);
    boolean existsByReporterIdAndContentTypeAndContentIdAndStatus(Long reporterId, String type, Long id, String status);
    long countByStatus(String status);
    long countByReporterId(Long reporterId);
    long countByReporterIdAndDecision(Long reporterId, String decision);
    long countByReporterIdAndStatusAndReporterSeenFalse(Long reporterId, String status);

    @Transactional @Modifying
    @Query("update ContentReport r set r.reporterSeen = true where r.reporterId = :uid and r.status = 'RESOLVED' and r.reporterSeen = false")
    int markSeen(@Param("uid") Long uid);

    @Transactional @Modifying
    @Query("update ContentReport r set r.reporterId = null where r.reporterId = :uid")
    void anonymizeReporter(@Param("uid") Long uid);
}
