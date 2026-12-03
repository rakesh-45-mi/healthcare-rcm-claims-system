package com.healthcare.rcm.repository;

import com.healthcare.rcm.entity.ClaimAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimAnalysisRepository extends JpaRepository<ClaimAnalysis, Long> {
    List<ClaimAnalysis> findByClaimIdOrderByAnalyzedAtDesc(Long claimId);
}
