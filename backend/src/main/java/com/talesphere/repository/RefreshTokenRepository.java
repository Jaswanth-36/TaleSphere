package com.talesphere.repository;

import com.talesphere.entity.RefreshToken;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String hash);

    @Transactional @Modifying
    @Query("update RefreshToken t set t.revokedAt = :now where t.userId = :uid and t.revokedAt is null")
    int revokeAll(@Param("uid") Long uid, @Param("now") Instant now);

    long countByUserIdAndRevokedAtIsNullAndExpiresAtAfter(Long userId, Instant now);

    @Transactional void deleteByUserId(Long userId);
}
