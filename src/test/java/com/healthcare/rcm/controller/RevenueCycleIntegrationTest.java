package com.healthcare.rcm.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.rcm.dto.request.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RevenueCycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullRevenueCycleBillingClaimsPaymentsAndReportsWorkflow() throws Exception {
        // 1. Register ADMIN
        RegisterRequest reg = new RegisterRequest();
        reg.setUsername("rcm_admin");
        reg.setEmail("rcm_admin@rcm-demo.test");
        reg.setPassword("AdminPass123!");
        reg.setFullName("RCM Admin");
        reg.setRole("ADMIN");

        MvcResult authRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(authRes.getResponse().getContentAsString()).get("token").asText();

        // 2. Create Patient
        PatientRequest pat = new PatientRequest();
        pat.setFirstName("Priya");
        pat.setLastName("Synthetic");
        pat.setDateOfBirth(LocalDate.of(1988, 3, 20));
        pat.setPhone("555-0202");
        MvcResult patRes = mockMvc.perform(post("/api/v1/patients")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pat)))
                .andExpect(status().isCreated())
                .andReturn();
        Long patientId = objectMapper.readTree(patRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Create Insurance Provider & Policy
        InsuranceProviderRequest prov = new InsuranceProviderRequest();
        prov.setName("BlueCross Demo");
        MvcResult provRes = mockMvc.perform(post("/api/v1/insurance/providers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prov)))
                .andExpect(status().isCreated())
                .andReturn();
        Long providerId = objectMapper.readTree(provRes.getResponse().getContentAsString()).get("id").asLong();

        InsurancePolicyRequest pol = new InsurancePolicyRequest();
        pol.setPolicyNumber("BC-DEMO-777");
        pol.setPatientId(patientId);
        pol.setProviderId(providerId);
        pol.setPlanName("Platinum PPO");
        pol.setCoveragePercentage(new BigDecimal("90.00"));
        pol.setDeductibleAmount(new BigDecimal("250.00"));
        pol.setEffectiveDate(LocalDate.of(2026, 1, 1));
        pol.setExpirationDate(LocalDate.of(2027, 1, 1));
        MvcResult polRes = mockMvc.perform(post("/api/v1/insurance/policies")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pol)))
                .andExpect(status().isCreated())
                .andReturn();
        Long policyId = objectMapper.readTree(polRes.getResponse().getContentAsString()).get("id").asLong();

        // 4. Create Invoice with 2 items ($1200 + $300 = $1500)
        InvoiceItemRequest item1 = new InvoiceItemRequest();
        item1.setServiceCode("70553");
        item1.setDescription("Brain MRI with contrast");
        item1.setQuantity(1);
        item1.setUnitPrice(new BigDecimal("1200.00"));

        InvoiceItemRequest item2 = new InvoiceItemRequest();
        item2.setServiceCode("99214");
        item2.setDescription("Specialist consultation");
        item2.setQuantity(1);
        item2.setUnitPrice(new BigDecimal("300.00"));

        InvoiceRequest invReq = new InvoiceRequest();
        invReq.setPatientId(patientId);
        invReq.setIssueDate(LocalDate.now());
        invReq.setDueDate(LocalDate.now().plusDays(30));
        invReq.setItems(List.of(item1, item2));

        MvcResult invRes = mockMvc.perform(post("/api/v1/invoices")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(1500.00))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        Long invoiceId = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("id").asLong();

        // 5. Submit Claim ($1500) & Approve it
        ClaimRequest claimReq = new ClaimRequest();
        claimReq.setPatientId(patientId);
        claimReq.setInvoiceId(invoiceId);
        claimReq.setPolicyId(policyId);
        claimReq.setDiagnosisCode("G43.909");
        claimReq.setProcedureCode("70553");
        claimReq.setClaimAmount(new BigDecimal("1500.00"));

        MvcResult claimRes = mockMvc.perform(post("/api/v1/claims")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(claimReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();
        Long claimId = objectMapper.readTree(claimRes.getResponse().getContentAsString()).get("id").asLong();

        ClaimStatusUpdateRequest approveReq = new ClaimStatusUpdateRequest();
        approveReq.setStatus("APPROVED");
        approveReq.setApprovedAmount(new BigDecimal("1500.00"));

        mockMvc.perform(patch("/api/v1/claims/" + claimId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 6. Record Payment with idempotency key & verify duplicate prevention
        PaymentRequest payReq = new PaymentRequest();
        payReq.setInvoiceId(invoiceId);
        payReq.setClaimId(claimId);
        payReq.setAmount(new BigDecimal("1500.00"));
        payReq.setPaymentMethod("INSURANCE_EFT");
        payReq.setIdempotencyKey("PAY-UNIQUE-KEY-001");

        MvcResult payRes = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receiptNumber").isNotEmpty())
                .andReturn();
        Long paymentId = objectMapper.readTree(payRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate payment -> 409 Conflict
        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isConflict());

        // Fetch receipt
        mockMvc.perform(get("/api/v1/payments/" + paymentId + "/receipt")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(1500.00));

        // 7. Verify Reports Summary & Monthly Breakdown
        mockMvc.perform(get("/api/v1/reports/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPatients").value(1))
                .andExpect(jsonPath("$.totalClaims").value(1))
                .andExpect(jsonPath("$.paidClaims").value(1))
                .andExpect(jsonPath("$.totalBillingAmount").value(1500.00))
                .andExpect(jsonPath("$.totalPaymentsAmount").value(1500.00))
                .andExpect(jsonPath("$.claimApprovalPercentage").value(100.0));

        mockMvc.perform(get("/api/v1/reports/monthly")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimsCount").value(1))
                .andExpect(jsonPath("$[0].totalBilled").value(1500.00))
                .andExpect(jsonPath("$[0].totalCollected").value(1500.00));
    }
}
