package com.talesphere.repository;

import com.talesphere.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

public interface OtpRepository extends JpaRepository<OtpVerification, Long> {
    @Transactional void deleteByEmail(String email);
    Optional<OtpVerification> findFirstByEmailAndPurposeOrderByIdDesc(String email, String purpose);
}
