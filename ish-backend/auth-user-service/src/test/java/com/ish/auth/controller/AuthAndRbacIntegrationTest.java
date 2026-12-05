package com.ish.auth.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.auth.dto.request.CreateUserRequest;
import com.ish.auth.dto.request.LoginRequest;
import com.ish.auth.dto.request.RegisterRequest;
import com.ish.auth.dto.request.UpdateUserRolesRequest;
import com.ish.auth.entity.Role;
import com.ish.auth.entity.User;
import com.ish.auth.repository.AuditLogRepository;
import com.ish.auth.repository.RoleRepository;
import com.ish.auth.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndRbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private AuditLogRepository auditLogRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String citizenToken;

    @BeforeEach
    void setUpFixtures() throws Exception {
        auditLogRepository.deleteAll();
        userRepository.deleteAll();

        Role sysAdminRole = roleRepository.findByName("ROLE_SYS_ADMIN").orElseThrow();
        Role citizenRole = roleRepository.findByName("ROLE_CITIZEN").orElseThrow();

        userRepository.save(User.builder()
                .userUuid(UUID.randomUUID().toString())
                .username("sys.admin")
                .email("admin@ish.test")
                .passwordHash(passwordEncoder.encode("AdminPass123!"))
                .firstName("System")
                .lastName("Admin")
                .active(true)
                .createdBy("TEST")
                .updatedBy("TEST")
                .roles(Set.of(sysAdminRole))
                .build());

        userRepository.save(User.builder()
                .userUuid(UUID.randomUUID().toString())
                .username("citizen.alice")
                .email("alice@ish.test")
                .passwordHash(passwordEncoder.encode("CitizenPass123!"))
                .firstName("Alice")
                .lastName("Citizen")
                .active(true)
                .createdBy("TEST")
                .updatedBy("TEST")
                .roles(Set.of(citizenRole))
                .build());

        adminToken = loginAndExtractAccessToken("sys.admin", "AdminPass123!");
        citizenToken = loginAndExtractAccessToken("citizen.alice", "CitizenPass123!");
    }

    @Test
    @DisplayName("Login issues JWT, sets HttpOnly refresh cookie, and supports refresh + logout revocation")
    void loginRefreshAndLogoutRevocationFlow() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("citizen.alice", "CitizenPass123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.roles", hasItem("ROLE_CITIZEN")))
                .andExpect(cookie().httpOnly(AuthController.REFRESH_COOKIE_NAME, true))
                .andReturn();

        JsonNode body = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = body.get("accessToken").asText();
        Cookie refreshCookie = loginResult.getResponse().getCookie(AuthController.REFRESH_COOKIE_NAME);
        assertNotNull(refreshCookie);

        // Refresh token exchange succeeds
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        Cookie rotatedCookie = refreshResult.getResponse().getCookie(AuthController.REFRESH_COOKIE_NAME);
        assertNotNull(rotatedCookie);

        // Replaying already-rotated refresh token fails with 401
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isUnauthorized());

        // Logout revokes the access token immediately
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .cookie(rotatedCookie))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("5 consecutive failed login attempts lock account with HTTP 423")
    void fiveFailedLoginsLockAccount() throws Exception {
        for (int attempt = 1; attempt <= 4; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new LoginRequest("citizen.alice", "WrongPass!"))))
                    .andExpect(status().isUnauthorized());
        }

        // 5th attempt triggers 423 Locked
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("citizen.alice", "WrongPass!"))))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.detail", containsString("Account locked for 30 minutes")));

        // Subsequent valid password is also rejected while locked
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("citizen.alice", "CitizenPass123!"))))
                .andExpect(status().isLocked());
    }

    @Test
    @DisplayName("Validation and duplicate checks return RFC 7807 400 and 409 responses")
    void validationAndDuplicateRegistrationChecks() throws Exception {
        // Missing/invalid fields -> 400
        RegisterRequest invalid = RegisterRequest.builder()
                .username("ab")
                .email("not-an-email")
                .password("short")
                .firstName("")
                .lastName("User")
                .build();

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").isArray());

        // Duplicate username -> 409
        RegisterRequest duplicate = RegisterRequest.builder()
                .username("citizen.alice")
                .email("unique.alice@ish.test")
                .password("ValidPass123!")
                .firstName("Alice")
                .lastName("Duplicate")
                .build();

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("RBAC restricts admin endpoints to ROLE_SYS_ADMIN and audits role updates")
    void rbacEnforcementAndAuditTrail() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized());

        // Citizen -> 403 on admin endpoints
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/audit/logs")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        // Citizen can view own profile
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("citizen.alice"));

        // SysAdmin provisions staff user -> 201 Created
        CreateUserRequest createStaff = CreateUserRequest.builder()
                .username("worker.bob")
                .email("bob@ish.test")
                .password("WorkerPass123!")
                .firstName("Bob")
                .lastName("Worker")
                .roles(Set.of("ROLE_CASEWORKER"))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createStaff)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles", hasItem("ROLE_CASEWORKER")))
                .andReturn();

        String bobUuid = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("userUuid").asText();

        // SysAdmin updates roles -> 200 OK & audited
        mockMvc.perform(put("/api/v1/users/" + bobUuid + "/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUserRolesRequest(Set.of("ROLE_SUPERVISOR")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", hasItem("ROLE_SUPERVISOR")));

        // Audit logs searchable by SysAdmin
        mockMvc.perform(get("/api/v1/audit/logs")
                        .param("actionType", "USER_ROLES_UPDATED")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].actorId").value("sys.admin"))
                .andExpect(jsonPath("$.content[0].resourceId").value(bobUuid));

        // Admin system status & roles catalog
        mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)));

        mockMvc.perform(get("/api/v1/admin/system-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRoles").value(9))
                .andExpect(jsonPath("$.totalUsers").value(3));
    }

    private String loginAndExtractAccessToken(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
