package com.healthcare.rcm.repository;

import com.healthcare.rcm.entity.Claim;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    Page<Claim> findByPatientId(Long patientId, Pageable pageable);
    Page<Claim> findByStatus(String status, Pageable pageable);
    long countByStatus(String status);
}
