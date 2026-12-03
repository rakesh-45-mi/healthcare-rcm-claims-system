package com.healthcare.rcm.repository;

import com.healthcare.rcm.entity.InsuranceProvider;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InsuranceProviderRepository extends JpaRepository<InsuranceProvider, Long> {
    boolean existsByNameIgnoreCase(String name);
}
