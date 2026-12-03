package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.response.AnalyticsSummaryResponse;
import com.healthcare.rcm.dto.response.MonthlyReportRow;
import com.healthcare.rcm.entity.Claim;
import com.healthcare.rcm.entity.Invoice;
import com.healthcare.rcm.entity.Payment;
import com.healthcare.rcm.repository.ClaimRepository;
import com.healthcare.rcm.repository.InvoiceRepository;
import com.healthcare.rcm.repository.PatientRepository;
import com.healthcare.rcm.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final PatientRepository patientRepository;
    private final ClaimRepository claimRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    @Transactional(readOnly = true)
    public AnalyticsSummaryResponse getSummary() {
        long totalPatients = patientRepository.count();
        long totalClaims = claimRepository.count();
        long approvedClaims = claimRepository.countByStatus("APPROVED");
        long paidClaims = claimRepository.countByStatus("PAID");
        long deniedClaims = claimRepository.countByStatus("DENIED");
        long pendingClaims = claimRepository.countByStatus("SUBMITTED") + claimRepository.countByStatus("UNDER_REVIEW");

        BigDecimal totalBilling = invoiceRepository.sumTotalBillingAmount();
        BigDecimal totalPayments = paymentRepository.sumCompletedPayments();

        long decidedApproved = approvedClaims + paidClaims;
        double approvalPct = totalClaims == 0
                ? 0.0
                : Math.round(((double) decidedApproved / totalClaims) * 10000.0) / 100.0;

        return AnalyticsSummaryResponse.builder()
                .totalPatients(totalPatients)
                .totalClaims(totalClaims)
                .approvedClaims(approvedClaims)
                .deniedClaims(deniedClaims)
                .pendingClaims(pendingClaims)
                .paidClaims(paidClaims)
                .totalBillingAmount(totalBilling)
                .totalPaymentsAmount(totalPayments)
                .claimApprovalPercentage(approvalPct)
                .build();
    }

    @Transactional(readOnly = true)
    public List<MonthlyReportRow> getMonthlyReport() {
        Map<String, long[]> claimStats = new TreeMap<>();
        Map<String, BigDecimal> billedByMonth = new TreeMap<>();
        Map<String, BigDecimal> collectedByMonth = new TreeMap<>();

        for (Claim c : claimRepository.findAll()) {
            String m = c.getSubmittedDate().format(MONTH_FMT);
            long[] counts = claimStats.computeIfAbsent(m, k -> new long[3]);
            counts[0]++;
            if ("APPROVED".equals(c.getStatus()) || "PAID".equals(c.getStatus())) {
                counts[1]++;
            } else if ("DENIED".equals(c.getStatus())) {
                counts[2]++;
            }
        }

        for (Invoice inv : invoiceRepository.findAll()) {
            String m = inv.getIssueDate().format(MONTH_FMT);
            billedByMonth.merge(m, inv.getTotalAmount(), BigDecimal::add);
        }

        for (Payment p : paymentRepository.findAll()) {
            if ("COMPLETED".equals(p.getPaymentStatus())) {
                String m = p.getPaymentDate().format(MONTH_FMT);
                collectedByMonth.merge(m, p.getAmount(), BigDecimal::add);
            }
        }

        Set<String> allMonths = new TreeSet<>();
        allMonths.addAll(claimStats.keySet());
        allMonths.addAll(billedByMonth.keySet());
        allMonths.addAll(collectedByMonth.keySet());

        List<MonthlyReportRow> rows = new ArrayList<>();
        for (String month : allMonths) {
            long[] counts = claimStats.getOrDefault(month, new long[3]);
            rows.add(MonthlyReportRow.builder()
                    .month(month)
                    .claimsCount(counts[0])
                    .approvedCount(counts[1])
                    .deniedCount(counts[2])
                    .totalBilled(billedByMonth.getOrDefault(month, BigDecimal.ZERO))
                    .totalCollected(collectedByMonth.getOrDefault(month, BigDecimal.ZERO))
                    .build());
        }
        return rows;
    }
}
