package com.healthcare.rcm.repository;

import com.healthcare.rcm.entity.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    boolean existsByLicenseNumber(String licenseNumber);
    boolean existsByEmail(String email);
    Page<Doctor> findBySpecializationContainingIgnoreCase(String specialization, Pageable pageable);
}
