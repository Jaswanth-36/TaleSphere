package com.talesphere.repository;

import com.talesphere.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    List<User> findByStatusAndDeactivatedAtBefore(String status, Instant before);
    long countByStatus(String status);
    boolean existsByIdAndStatus(Long id, String status);
    long countByCreatedAtAfter(Instant since);

    /** Admin directory search. Empty strings mean "no filter". */
    @Query("select u from User u where (lower(u.name) like lower(concat('%', :q, '%')) or lower(u.email) like lower(concat('%', :q, '%')))"
         + " and (:status = '' or u.status = :status) and (:role = '' or u.role = :role)"
         + " and u.createdAt >= :joinedAfter"
         + " and (:inactive = false or coalesce(u.lastLoginAt, u.createdAt) < :inactiveBefore)")
    Page<User> search(@Param("q") String q, @Param("status") String status, @Param("role") String role,
                      @Param("joinedAfter") Instant joinedAfter, @Param("inactive") boolean inactive,
                      @Param("inactiveBefore") Instant inactiveBefore, Pageable pageable);
}
