package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.response.AnalyticsSummaryResponse;
import com.healthcare.rcm.dto.response.MonthlyReportRow;
import com.healthcare.rcm.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports & Analytics", description = "RCM KPIs, claim approval rates, and monthly financial reports")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'BILLING_STAFF', 'INSURANCE_STAFF')")
    @Operation(summary = "Get overall RCM analytics summary")
    public ResponseEntity<AnalyticsSummaryResponse> summary() {
        return ResponseEntity.ok(reportService.getSummary());
    }

    @GetMapping("/monthly")
    @PreAuthorize("hasAnyRole('ADMIN', 'BILLING_STAFF', 'INSURANCE_STAFF')")
    @Operation(summary = "Get monthly billing, claims, and collections breakdown")
    public ResponseEntity<List<MonthlyReportRow>> monthly() {
        return ResponseEntity.ok(reportService.getMonthlyReport());
    }
}
