package com.ish.intake.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.intake.dto.request.AddAssetRequest;
import com.ish.intake.dto.request.AddExpenseRequest;
import com.ish.intake.dto.request.AddHouseholdMemberRequest;
import com.ish.intake.dto.request.AddIncomeRequest;
import com.ish.intake.dto.request.CreateApplicationRequest;
import com.ish.intake.dto.request.SubmitApplicationRequest;
import com.ish.intake.entity.IncomeFrequency;
import com.ish.intake.repository.BenefitApplicationRepository;
import com.ish.intake.repository.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationIntakeIntegrationTest {

    static {
        System.setProperty("ish.encryption.secret", "TEST_ONLY_32_BYTE_AES256_KEY_001");
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private BenefitApplicationRepository applicationRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private String citizenAToken;
    private String citizenBToken;
    private String caseworkerToken;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        applicationRepository.deleteAll();

        citizenAToken = jwtTokenProvider.generateAccessToken(
                "cit-uuid-a", "citizen.a", "a@ish.test",
                List.of("ROLE_CITIZEN"), List.of("APP_CREATE", "APP_READ", "APP_SUBMIT"));

        citizenBToken = jwtTokenProvider.generateAccessToken(
                "cit-uuid-b", "citizen.b", "b@ish.test",
                List.of("ROLE_CITIZEN"), List.of("APP_CREATE", "APP_READ", "APP_SUBMIT"));

        caseworkerToken = jwtTokenProvider.generateAccessToken(
                "cw-uuid-1", "worker.jane", "jane@ish.test",
                List.of("ROLE_CASEWORKER"), List.of("APP_READ", "APP_CREATE"));
    }

    @Test
    @DisplayName("Full intake lifecycle: draft -> household -> income/assets/expenses -> expedited submit + outbox")
    void fullIntakeLifecycleAndExpeditedTriage() throws Exception {
        CreateApplicationRequest createReq = CreateApplicationRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .ssn("999-12-4455")
                .dateOfBirth(LocalDate.of(1990, 5, 10))
                .gender("MALE")
                .residentialAddressLine1("100 Civic Center")
                .city("Springfield")
                .state("IL")
                .zipCode("62701")
                .county("Sangamon")
                .phoneNumber("555-0199")
                .email("john.doe@ish.test")
                .programsRequested(List.of("SNAP", "MEDICAID"))
                .build();

        MvcResult createRes = mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.primaryApplicantSsnMasked").value("***-**-4455"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.householdMembers", hasSize(1)))
                .andReturn();

        JsonNode appNode = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String appNumber = appNode.get("applicationNumber").asText();
        String headUuid = appNode.get("householdMembers").get(0).get("memberUuid").asText();

        // Add spouse member
        AddHouseholdMemberRequest spouseReq = AddHouseholdMemberRequest.builder()
                .firstName("Jane")
                .lastName("Doe")
                .relationshipToHead("SPOUSE")
                .dateOfBirth(LocalDate.of(1992, 3, 22))
                .gender("FEMALE")
                .ssn("999-12-4456")
                .build();

        mockMvc.perform(post("/api/v1/applications/" + appNumber + "/household-members")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(spouseReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ssnMasked").value("***-**-4456"));

        // Add minimal income (< $150) & assets (<= $100) -> triggers 7-day expedited SNAP triage
        mockMvc.perform(post("/api/v1/applications/" + appNumber + "/incomes")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(AddIncomeRequest.builder()
                                .memberUuid(headUuid)
                                .incomeType("WAGES")
                                .employerName("Part Time Helper")
                                .frequency(IncomeFrequency.MONTHLY)
                                .grossAmount(new BigDecimal("100.00"))
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.standardizedMonthlyAmount").value(100.00));

        mockMvc.perform(post("/api/v1/applications/" + appNumber + "/assets")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(AddAssetRequest.builder()
                                .memberUuid(headUuid)
                                .assetType("CHECKING")
                                .institutionName("Community Bank")
                                .countableValue(new BigDecimal("50.00"))
                                .exempt(false)
                                .build())))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/applications/" + appNumber + "/expenses")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(AddExpenseRequest.builder()
                                .expenseType("RENT")
                                .monthlyAmount(new BigDecimal("650.00"))
                                .build())))
                .andExpect(status().isOk());

        // Submit application
        mockMvc.perform(post("/api/v1/applications/" + appNumber + "/submit")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitApplicationRequest(true, "John Doe", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.expedited").value(true))
                .andExpect(jsonPath("$.duplicateCheckStatus").value("CLEAR"))
                .andExpect(jsonPath("$.householdMembers", hasSize(2)));

        assertEquals(1, outboxEventRepository.count());

        // Cannot modify after submission -> 422
        mockMvc.perform(post("/api/v1/applications/" + appNumber + "/expenses")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(AddExpenseRequest.builder()
                                .expenseType("UTILITY_HEATING")
                                .monthlyAmount(new BigDecimal("90.00"))
                                .build())))
                .andExpect(status().isUnprocessableEntity());

        // Citizen B cannot view Citizen A's application -> 403
        mockMvc.perform(get("/api/v1/applications/" + appNumber)
                        .header("Authorization", "Bearer " + citizenBToken))
                .andExpect(status().isForbidden());

        // Caseworker can search and view application
        mockMvc.perform(get("/api/v1/applications")
                        .param("expedited", "true")
                        .header("Authorization", "Bearer " + caseworkerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].applicationNumber").value(appNumber));

        // Duplicate check still blocks overlapping program after submission -> 409 Conflict
        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("DUPLICATE_APPLICATION_EXISTS")));
    }

    @Test
    @DisplayName("Duplicate screening blocks overlapping active SSN + program with 409 Conflict")
    void duplicateDetectionBlocksOverlappingActiveApplication() throws Exception {
        CreateApplicationRequest first = CreateApplicationRequest.builder()
                .firstName("Sam")
                .lastName("Taylor")
                .ssn("999-88-7766")
                .dateOfBirth(LocalDate.of(1985, 7, 1))
                .gender("MALE")
                .residentialAddressLine1("200 Main St")
                .city("Chicago")
                .state("IL")
                .zipCode("60601")
                .county("Cook")
                .phoneNumber("555-0200")
                .email("sam@ish.test")
                .programsRequested(List.of("SNAP"))
                .build();

        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        // Second request with same SSN & overlapping SNAP -> 409
        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("DUPLICATE_APPLICATION_EXISTS")));
    }

    @Test
    @DisplayName("Health check is public and invalid input returns RFC 7807 400")
    void healthAndValidationContracts() throws Exception {
        mockMvc.perform(get("/api/v1/applications/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }
}
