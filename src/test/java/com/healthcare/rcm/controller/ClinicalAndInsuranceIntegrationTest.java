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
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClinicalAndInsuranceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAdminAndGetToken() throws Exception {
        RegisterRequest admin = new RegisterRequest();
        admin.setUsername("stage3_admin");
        admin.setEmail("stage3_admin@rcm-demo.test");
        admin.setPassword("AdminPass123!");
        admin.setFullName("Stage 3 Admin");
        admin.setRole("ADMIN");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(admin)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void endToEndPatientDoctorAppointmentAndInsuranceWorkflow() throws Exception {
        String token = registerAdminAndGetToken();

        // 1. Create Patient (synthetic demo data)
        PatientRequest patientReq = new PatientRequest();
        patientReq.setFirstName("Aarav");
        patientReq.setLastName("Demo");
        patientReq.setDateOfBirth(LocalDate.of(1992, 5, 14));
        patientReq.setGender("Male");
        patientReq.setPhone("555-0101");
        patientReq.setEmail("aarav.demo@example.test");

        MvcResult patResult = mockMvc.perform(post("/api/v1/patients")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patientReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientCode").isNotEmpty())
                .andReturn();
        Long patientId = objectMapper.readTree(patResult.getResponse().getContentAsString()).get("id").asLong();

        // Search patient
        mockMvc.perform(get("/api/v1/patients?search=Aarav")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("Aarav"));

        // 2. Create Doctor
        DoctorRequest doctorReq = new DoctorRequest();
        doctorReq.setFirstName("Meera");
        doctorReq.setLastName("Nair");
        doctorReq.setSpecialization("Cardiology");
        doctorReq.setLicenseNumber("LIC-DEMO-9001");
        doctorReq.setEmail("dr.meera@example.test");
        doctorReq.setAvailabilitySchedule("Mon-Fri 09:00-17:00");

        MvcResult docResult = mockMvc.perform(post("/api/v1/doctors")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doctorReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.doctorCode").isNotEmpty())
                .andReturn();
        Long doctorId = objectMapper.readTree(docResult.getResponse().getContentAsString()).get("id").asLong();

        // 3. Book Appointment
        LocalDateTime slot = LocalDateTime.now().plusDays(3).withNano(0);
        AppointmentRequest aptReq = new AppointmentRequest();
        aptReq.setPatientId(patientId);
        aptReq.setDoctorId(doctorId);
        aptReq.setAppointmentDateTime(slot);
        aptReq.setReason("Annual heart checkup");

        MvcResult aptResult = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aptReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn();
        Long appointmentId = objectMapper.readTree(aptResult.getResponse().getContentAsString()).get("id").asLong();

        // Double-booking same doctor at same time -> 409 Conflict
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aptReq)))
                .andExpect(status().isConflict());

        // Cancel appointment
        mockMvc.perform(post("/api/v1/appointments/" + appointmentId + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // 4. Create Insurance Provider & Policy
        InsuranceProviderRequest provReq = new InsuranceProviderRequest();
        provReq.setName("Apex Health Demo Insurance");
        provReq.setContactEmail("claims@apex-demo.test");

        MvcResult provResult = mockMvc.perform(post("/api/v1/insurance/providers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(provReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long providerId = objectMapper.readTree(provResult.getResponse().getContentAsString()).get("id").asLong();

        InsurancePolicyRequest polReq = new InsurancePolicyRequest();
        polReq.setPolicyNumber("POL-DEMO-2026-001");
        polReq.setPatientId(patientId);
        polReq.setProviderId(providerId);
        polReq.setPlanName("Gold PPO");
        polReq.setCoveragePercentage(new BigDecimal("85.00"));
        polReq.setDeductibleAmount(new BigDecimal("500.00"));
        polReq.setMaxCoverageAmount(new BigDecimal("100000.00"));
        polReq.setEffectiveDate(LocalDate.of(2026, 1, 1));
        polReq.setExpirationDate(LocalDate.of(2027, 1, 1));

        mockMvc.perform(post("/api/v1/insurance/policies")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(polReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.policyNumber").value("POL-DEMO-2026-001"));

        // Invalid date range (expiration before effective) -> 400 Bad Request
        polReq.setPolicyNumber("POL-DEMO-BAD-DATES");
        polReq.setExpirationDate(LocalDate.of(2025, 1, 1));
        mockMvc.perform(post("/api/v1/insurance/policies")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(polReq)))
                .andExpect(status().isBadRequest());
    }
}
