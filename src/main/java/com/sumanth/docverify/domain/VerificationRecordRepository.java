package com.sumanth.docverify.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface VerificationRecordRepository extends JpaRepository<VerificationRecord, UUID> {

    List<VerificationRecord> findTop50ByOrderByCreatedAtDesc();
}
