package com.healthcare.rcm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.rcm.dto.request.ClaimAnalysisRequest;
import com.healthcare.rcm.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

class PythonAnalyzerClientTest {

    private MockRestServiceServer mockServer;
    private PythonAnalyzerClient client;
    private Claim sampleClaim;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://python-analyzer.test");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        client = new PythonAnalyzerClient(builder.build(), new ObjectMapper());
        ReflectionTestUtils.setField(client, "baseUrl", "http://python-analyzer.test");

        InsuranceProvider provider = InsuranceProvider.builder().name("BlueCross Demo").build();
        InsurancePolicy policy = InsurancePolicy.builder().policyNumber("POL-1").provider(provider).build();
        Invoice invoice = Invoice.builder().issueDate(LocalDate.of(2026, 11, 1)).build();
        sampleClaim = Claim.builder()
                .claimNumber("CLM-20261203-TEST")
                .policy(policy)
                .invoice(invoice)
                .diagnosisCode("G43.909")
                .procedureCode("70553")
                .claimAmount(new BigDecimal("1500.00"))
                .submittedDate(LocalDate.of(2026, 12, 1))
                .denialReason("Prior authorization missing")
                .build();
    }

    @Test
    void analyzeClaimParsesPythonFastApiResponse() {
        String mockPythonResponse = """
                {
                  "root_cause_analysis": {
                    "primary_root_cause": "Missing Prior Authorization (CO-197)",
                    "summary": "CPT 70553 requires documented prior authorization before service.",
                    "appeal_success_probability": 0.78
                  },
                  "appeal_letter": "Dear Appeals Committee, please reconsider claim CLM-CUSTOM-001...",
                  "llm_engine_used": "offline-policy-grounded",
                  "vector_backend_used": "local-tfidf"
                }
                """;

        mockServer.expect(requestTo("http://python-analyzer.test/analyze-denial"))
                .andExpect(method(POST))
                .andRespond(withSuccess(mockPythonResponse, MediaType.APPLICATION_JSON));

        ClaimAnalysis result = client.analyzeClaim(sampleClaim, new ClaimAnalysisRequest());

        mockServer.verify();
        assertThat(result.getAnalysisStatus()).isEqualTo("COMPLETED");
        assertThat(result.getPrediction()).isEqualTo("Missing Prior Authorization (CO-197)");
        assertThat(result.getRiskScore()).isEqualByComparingTo("0.7800");
        assertThat(result.getExplanation()).contains("CPT 70553");
        assertThat(result.getExplanation()).contains("Draft Appeal Letter");
    }

    @Test
    void analyzeClaimHandlesUnavailablePythonServiceGracefully() {
        mockServer.expect(requestTo("http://python-analyzer.test/analyze-denial"))
                .andExpect(method(POST))
                .andRespond(withServerError());

        ClaimAnalysis result = client.analyzeClaim(sampleClaim, new ClaimAnalysisRequest());

        mockServer.verify();
        assertThat(result.getAnalysisStatus()).isEqualTo("UNAVAILABLE");
        assertThat(result.getPrediction()).isEqualTo("ANALYZER_UNAVAILABLE");
        assertThat(result.getExplanation()).contains("could not be reached");
    }
}
