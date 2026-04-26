package com.events.platform.attendee.repository;

import com.events.platform.attendee.entity.OtpCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {
    Optional<OtpCode> findFirstByEmailAndUsedFalseAndPurposeOrderByCreatedAtDesc(String email, OtpCode.Purpose purpose);
}
