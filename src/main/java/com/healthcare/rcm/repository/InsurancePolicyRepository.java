package com.healthcare.rcm.repository;

import com.healthcare.rcm.entity.InsurancePolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InsurancePolicyRepository extends JpaRepository<InsurancePolicy, Long> {
    boolean existsByPolicyNumber(String policyNumber);
    List<InsurancePolicy> findByPatientId(Long patientId);
}
