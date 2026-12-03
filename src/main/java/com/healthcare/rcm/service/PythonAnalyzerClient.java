package com.healthcare.rcm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.rcm.dto.request.ClaimAnalysisRequest;
import com.healthcare.rcm.entity.Claim;
import com.healthcare.rcm.entity.ClaimAnalysis;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Integrates with the Python FastAPI Healthcare Claims Denial Analyzer (app/api.py):
 * - GET  /health
 * - POST /analyze-denial
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PythonAnalyzerClient {

    private final RestClient pythonAnalyzerRestClient;
    private final ObjectMapper objectMapper;

    @Value("${app.python-analyzer.base-url:http://127.0.0.1:8000}")
    private String baseUrl;

    public Map<String, Object> checkHealth() {
        try {
            String body = pythonAnalyzerRestClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(String.class);
            JsonNode json = objectMapper.readTree(body);
            return Map.of(
                    "reachable", true,
                    "serviceUrl", baseUrl,
                    "status", json.path("status").asText("ok"),
                    "vectorBackend", json.path("vector_backend").asText("unknown")
            );
        } catch (Exception ex) {
            log.warn("Python analyzer health check failed at {}: {}", baseUrl, ex.getMessage());
            return Map.of(
                    "reachable", false,
                    "serviceUrl", baseUrl,
                    "error", "Python Healthcare Claims Denial Analyzer is currently unavailable: " + ex.getMessage()
            );
        }
    }

    public ClaimAnalysis analyzeClaim(Claim claim, ClaimAnalysisRequest overrides) {
        Map<String, Object> payload = buildAnalyzeDenialPayload(claim, overrides);
        String endpointUrl = baseUrl + "/analyze-denial";

        try {
            String rawJson = pythonAnalyzerRestClient.post()
                    .uri("/analyze-denial")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode rca = root.path("root_cause_analysis");

            String prediction = extractPrediction(rca, root);
            BigDecimal riskScore = extractRiskScore(rca, root);
            String explanation = extractExplanation(rca, root);

            return ClaimAnalysis.builder()
                    .claim(claim)
                    .prediction(prediction)
                    .riskScore(riskScore)
                    .explanation(explanation)
                    .rawResponse(rawJson)
                    .analyzerServiceUrl(endpointUrl)
                    .analysisStatus("COMPLETED")
                    .analyzedAt(LocalDateTime.now())
                    .build();

        } catch (Exception ex) {
            log.warn("Python analyzer unavailable for claim {} at {}: {}",
                    claim.getClaimNumber(), endpointUrl, ex.getMessage());

            return ClaimAnalysis.builder()
                    .claim(claim)
                    .prediction("ANALYZER_UNAVAILABLE")
                    .riskScore(null)
                    .explanation("Python Healthcare Claims Denial Analyzer could not be reached (" + ex.getMessage()
                            + "). The claim remains safely saved in the Java RCM system; retry analysis once the Python FastAPI service is running.")
                    .rawResponse(null)
                    .analyzerServiceUrl(endpointUrl)
                    .analysisStatus("UNAVAILABLE")
                    .analyzedAt(LocalDateTime.now())
                    .build();
        }
    }

    private Map<String, Object> buildAnalyzeDenialPayload(Claim claim, ClaimAnalysisRequest overrides) {
        String denialReason = (overrides != null && overrides.getDenialReason() != null && !overrides.getDenialReason().isBlank())
                ? overrides.getDenialReason()
                : (claim.getDenialReason() != null && !claim.getDenialReason().isBlank()
                ? claim.getDenialReason()
                : "Pre-submission denial risk screening");

        String denialCode = (overrides != null && overrides.getDenialCode() != null && !overrides.getDenialCode().isBlank())
                ? overrides.getDenialCode()
                : "CO-197";

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("payer", claim.getPolicy().getProvider().getName());
        payload.put("cpt_code", claim.getProcedureCode());
        payload.put("cpt_description", (overrides != null && overrides.getCptDescription() != null)
                ? overrides.getCptDescription()
                : "Procedure " + claim.getProcedureCode());
        payload.put("icd10_code", claim.getDiagnosisCode());
        payload.put("denial_code", denialCode);
        payload.put("denial_reason", denialReason);
        payload.put("billed_amount", claim.getClaimAmount());
        payload.put("service_date", claim.getInvoice().getIssueDate().toString());
        payload.put("submission_date", claim.getSubmittedDate().toString());
        payload.put("prior_auth_number", (overrides != null && overrides.getPriorAuthNumber() != null)
                ? overrides.getPriorAuthNumber()
                : "MISSING");
        payload.put("provider_name", (overrides != null && overrides.getProviderName() != null)
                ? overrides.getProviderName()
                : "Attending Physician");
        payload.put("clinical_notes", (overrides != null && overrides.getClinicalNotes() != null)
                ? overrides.getClinicalNotes()
                : "");
        payload.put("top_k_policies", (overrides != null && overrides.getTopKPolicies() != null)
                ? overrides.getTopKPolicies()
                : 4);
        return payload;
    }

    private String extractPrediction(JsonNode rca, JsonNode root) {
        if (rca.hasNonNull("primary_root_cause")) {
            return truncate(rca.get("primary_root_cause").asText(), 80);
        }
        if (rca.hasNonNull("denial_category")) {
            return truncate(rca.get("denial_category").asText(), 80);
        }
        if (rca.hasNonNull("prediction")) {
            return truncate(rca.get("prediction").asText(), 80);
        }
        String engine = root.path("llm_engine_used").asText("ANALYZED");
        return truncate("ANALYZED (" + engine + ")", 80);
    }

    private BigDecimal extractRiskScore(JsonNode rca, JsonNode root) {
        String[] candidates = {"risk_score", "appeal_success_probability", "confidence_score", "overturn_probability"};
        for (String field : candidates) {
            JsonNode node = rca.has(field) ? rca.get(field) : root.get(field);
            if (node != null && node.isNumber()) {
                double val = node.asDouble();
                if (val > 1.0 && val <= 100.0) {
                    val = val / 100.0;
                }
                if (val >= 0.0 && val <= 1.0) {
                    return BigDecimal.valueOf(val).setScale(4, RoundingMode.HALF_UP);
                }
            }
        }
        return null;
    }

    private String extractExplanation(JsonNode rca, JsonNode root) {
        StringBuilder sb = new StringBuilder();
        if (rca.hasNonNull("summary")) {
            sb.append(rca.get("summary").asText());
        } else if (rca.hasNonNull("explanation")) {
            sb.append(rca.get("explanation").asText());
        } else if (!rca.isMissingNode() && !rca.isNull()) {
            sb.append(rca.toString());
        }
        if (root.hasNonNull("appeal_letter") && !root.get("appeal_letter").asText().isBlank()) {
            if (!sb.isEmpty()) {
                sb.append("\n\n--- Draft Appeal Letter ---\n");
            }
            sb.append(root.get("appeal_letter").asText());
        }
        return sb.isEmpty() ? "Analysis completed by Python service." : sb.toString();
    }

    private String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
