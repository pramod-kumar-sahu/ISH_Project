package com.ish.auth.service;

import com.ish.auth.dto.request.LoginRequest;
import com.ish.auth.dto.request.RegisterRequest;
import com.ish.auth.dto.response.UserResponse;
import com.ish.auth.entity.Permission;
import com.ish.auth.entity.Role;
import com.ish.auth.entity.User;
import com.ish.auth.exception.AccountLockedException;
import com.ish.auth.exception.InvalidCredentialsException;
import com.ish.auth.exception.TokenValidationException;
import com.ish.auth.repository.RoleRepository;
import com.ish.auth.repository.UserRepository;
import com.ish.auth.service.impl.AuthServiceImpl;
import com.ish.common.exception.DuplicateEntityException;
import com.ish.common.security.jwt.JwtProperties;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.common.security.revocation.InMemoryTokenRevocationStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String TEST_SECRET =
            "TEST_ONLY_HS512_SIGNING_KEY_64_BYTES_LONG_FOR_UNIT_TESTS_0123456789";

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private AuditService auditService;

    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider jwtTokenProvider;
    private InMemoryTokenRevocationStore revocationStore;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        JwtProperties jwtProps = new JwtProperties();
        jwtProps.setSecret(TEST_SECRET);
        jwtProps.setAccessTokenExpirationSeconds(900);
        jwtProps.setRefreshTokenExpirationSeconds(604800);

        jwtTokenProvider = new JwtTokenProvider(jwtProps);
        revocationStore = new InMemoryTokenRevocationStore();
        authService = new AuthServiceImpl(
                userRepository, roleRepository, passwordEncoder,
                jwtTokenProvider, jwtProps, revocationStore, auditService);
    }

    @Test
    void loginSuccessResetsFailuresAndIssuesTokens() {
        Role role = Role.builder()
                .name("ROLE_CASEWORKER")
                .description("Caseworker")
                .permissions(Set.of(Permission.builder().permissionName("APP_READ").build()))
                .build();
        User user = User.builder()
                .userUuid("uuid-worker-1")
                .username("worker.jane")
                .email("jane@ish.test")
                .passwordHash(passwordEncoder.encode("SecurePass123!"))
                .firstName("Jane")
                .lastName("Doe")
                .active(true)
                .failedLoginAttempts(2)
                .roles(Set.of(role))
                .build();

        when(userRepository.findByUsernameIgnoreCase("worker.jane")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthService.AuthResult result = authService.login(
                new LoginRequest("worker.jane", "SecurePass123!"), "127.0.0.1");

        assertNotNull(result.getTokenResponse().getAccessToken());
        assertNotNull(result.getRefreshToken());
        assertEquals(0, user.getFailedLoginAttempts());
        assertEquals("worker.jane", result.getTokenResponse().getUser().getUsername());
        verify(auditService).recordEvent(eq("worker.jane"), eq("ROLE_CASEWORKER"), eq("127.0.0.1"),
                eq("USER_LOGIN_SUCCESS"), eq("USER"), eq("uuid-worker-1"), any(), any());
    }

    @Test
    void fifthFailedLoginLocksAccount() {
        User user = User.builder()
                .userUuid("uuid-sup-1")
                .username("supervisor.mark")
                .email("mark@ish.test")
                .passwordHash(passwordEncoder.encode("CorrectPass123!"))
                .firstName("Mark")
                .lastName("Lee")
                .active(true)
                .failedLoginAttempts(4)
                .roles(Set.of(Role.builder().name("ROLE_SUPERVISOR").description("Sup").build()))
                .build();

        when(userRepository.findByUsernameIgnoreCase("supervisor.mark")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(AccountLockedException.class, () ->
                authService.login(new LoginRequest("supervisor.mark", "WrongPass"), "127.0.0.1"));

        assertTrue(user.isCurrentlyLocked(Instant.now()));
        assertEquals(5, user.getFailedLoginAttempts());
    }

    @Test
    void inactiveUserCannotLogin() {
        User user = User.builder()
                .userUuid("uuid-inactive")
                .username("disabled.user")
                .email("disabled@ish.test")
                .passwordHash(passwordEncoder.encode("Pass1234!"))
                .firstName("Dis")
                .lastName("Abled")
                .active(false)
                .roles(Set.of())
                .build();

        when(userRepository.findByUsernameIgnoreCase("disabled.user")).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class, () ->
                authService.login(new LoginRequest("disabled.user", "Pass1234!"), "127.0.0.1"));
    }

    @Test
    void registerCitizenRejectsDuplicateUsername() {
        when(userRepository.existsByUsernameIgnoreCase("citizen.one")).thenReturn(true);

        RegisterRequest req = RegisterRequest.builder()
                .username("citizen.one")
                .email("citizen@ish.test")
                .password("CitizenPass123!")
                .firstName("Alex")
                .lastName("Ray")
                .build();

        assertThrows(DuplicateEntityException.class, () -> authService.registerCitizen(req, "127.0.0.1"));
    }

    @Test
    void registerCitizenAssignsCitizenRole() {
        Role citizenRole = Role.builder().name("ROLE_CITIZEN").description("Citizen").build();
        when(userRepository.existsByUsernameIgnoreCase("citizen.new")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("new@ish.test")).thenReturn(false);
        when(roleRepository.findByName("ROLE_CITIZEN")).thenReturn(Optional.of(citizenRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        RegisterRequest req = RegisterRequest.builder()
                .username("citizen.new")
                .email("new@ish.test")
                .password("CitizenPass123!")
                .firstName("Maya")
                .lastName("Lin")
                .build();

        UserResponse res = authService.registerCitizen(req, "127.0.0.1");
        assertEquals("citizen.new", res.getUsername());
        assertEquals(java.util.List.of("ROLE_CITIZEN"), res.getRoles());
    }

    @Test
    void logoutRevokesTokensAndPreventsRefreshReplay() {
        User user = User.builder()
                .userUuid("uuid-cit-9")
                .username("cit.nine")
                .email("cit9@ish.test")
                .passwordHash(passwordEncoder.encode("Pass1234!"))
                .firstName("Cit")
                .lastName("Nine")
                .active(true)
                .roles(Set.of(Role.builder().name("ROLE_CITIZEN").description("Citizen").build()))
                .build();
        when(userRepository.findByUsernameIgnoreCase("cit.nine")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthService.AuthResult loginRes = authService.login(new LoginRequest("cit.nine", "Pass1234!"), "127.0.0.1");
        authService.logout(loginRes.getTokenResponse().getAccessToken(), loginRes.getRefreshToken(), "127.0.0.1");

        String jti = jwtTokenProvider.parseAndValidate(loginRes.getTokenResponse().getAccessToken()).getJti();
        assertTrue(revocationStore.isTokenRevoked(jti));
        assertThrows(TokenValidationException.class, () ->
                authService.refresh(loginRes.getRefreshToken(), "127.0.0.1"));
    }
}
