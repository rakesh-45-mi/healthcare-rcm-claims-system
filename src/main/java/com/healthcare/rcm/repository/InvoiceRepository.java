package com.healthcare.rcm.repository;

import com.healthcare.rcm.entity.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Page<Invoice> findByPatientId(Long patientId, Pageable pageable);
    Page<Invoice> findByStatus(String status, Pageable pageable);

    @Query("SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i")
    BigDecimal sumTotalBillingAmount();
}
