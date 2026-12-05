package com.ish.auth.service.impl;

import com.ish.auth.dto.request.LoginRequest;
import com.ish.auth.dto.request.RegisterRequest;
import com.ish.auth.dto.response.AuthTokenResponse;
import com.ish.auth.dto.response.UserResponse;
import com.ish.auth.entity.Role;
import com.ish.auth.entity.User;
import com.ish.auth.exception.AccountLockedException;
import com.ish.auth.exception.InvalidCredentialsException;
import com.ish.auth.exception.TokenValidationException;
import com.ish.auth.mapper.UserMapper;
import com.ish.auth.repository.RoleRepository;
import com.ish.auth.repository.UserRepository;
import com.ish.auth.service.AuditService;
import com.ish.auth.service.AuthService;
import com.ish.common.exception.DuplicateEntityException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.jwt.JwtProperties;
import com.ish.common.security.jwt.JwtTokenClaims;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.common.security.revocation.TokenRevocationStore;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCKOUT_DURATION = Duration.ofMinutes(30);
    private static final String DEFAULT_CITIZEN_ROLE = "ROLE_CITIZEN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final TokenRevocationStore tokenRevocationStore;
    private final AuditService auditService;

    @Override
    @Transactional(noRollbackFor = {InvalidCredentialsException.class, AccountLockedException.class})
    public AuthResult login(LoginRequest request, String clientIp) {
        String identifier = request.getUsernameOrEmail().trim();
        User user = findUserByIdentifier(identifier)
                .orElseThrow(() -> {
                    auditService.recordEvent(identifier, "NONE", clientIp,
                            "USER_LOGIN_FAILED", "USER", identifier,
                            null, Map.of("reason", "USER_NOT_FOUND"));
                    return new InvalidCredentialsException("Invalid username/email or password");
                });

        Instant now = Instant.now();
        if (!user.isActive()) {
            auditService.recordEvent(user.getUsername(), primaryRole(user), clientIp,
                    "USER_LOGIN_REJECTED_INACTIVE", "USER", user.getUserUuid(),
                    null, Map.of("active", false));
            throw new InvalidCredentialsException("Account is deactivated. Contact your system administrator.");
        }

        if (user.isCurrentlyLocked(now)) {
            auditService.recordEvent(user.getUsername(), primaryRole(user), clientIp,
                    "USER_LOGIN_BLOCKED_LOCKED", "USER", user.getUserUuid(),
                    null, Map.of("lockedUntil", user.getAccountLockedUntil().toString()));
            throw new AccountLockedException(
                    "Account locked for 30 minutes due to excessive failed attempts");
        }

        // Reset expired lock if lockout window has elapsed
        if (user.getAccountLockedUntil() != null && !user.isCurrentlyLocked(now)) {
            user.setAccountLockedUntil(null);
            user.setFailedLoginAttempts(0);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            user.setUpdatedBy(user.getUsername());

            if (attempts >= MAX_FAILED_ATTEMPTS) {
                Instant lockedUntil = now.plus(LOCKOUT_DURATION);
                user.setAccountLockedUntil(lockedUntil);
                userRepository.save(user);
                auditService.recordEvent(user.getUsername(), primaryRole(user), clientIp,
                        "USER_ACCOUNT_LOCKED", "USER", user.getUserUuid(),
                        null, Map.of("failedAttempts", attempts, "lockedUntil", lockedUntil.toString()));
                throw new AccountLockedException(
                        "Account locked for 30 minutes due to excessive failed attempts");
            }

            userRepository.save(user);
            auditService.recordEvent(user.getUsername(), primaryRole(user), clientIp,
                    "USER_LOGIN_FAILED", "USER", user.getUserUuid(),
                    null, Map.of("failedAttempts", attempts));
            throw new InvalidCredentialsException("Invalid username/email or password");
        }

        user.setFailedLoginAttempts(0);
        user.setAccountLockedUntil(null);
        user.setUpdatedBy(user.getUsername());
        userRepository.save(user);

        AuthResult result = issueTokens(user);
        auditService.recordEvent(user.getUsername(), primaryRole(user), clientIp,
                "USER_LOGIN_SUCCESS", "USER", user.getUserUuid(),
                null, Map.of("roles", result.getTokenResponse().getUser().getRoles()));
        return result;
    }

    @Override
    @Transactional
    public UserResponse registerCitizen(RegisterRequest request, String clientIp) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateEntityException("Username '" + username + "' is already registered");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEntityException("Email '" + email + "' is already registered");
        }

        Role citizenRole = roleRepository.findByName(DEFAULT_CITIZEN_ROLE)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", DEFAULT_CITIZEN_ROLE));

        User user = User.builder()
                .userUuid(UUID.randomUUID().toString())
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .phoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber().trim() : null)
                .active(true)
                .mfaEnabled(false)
                .failedLoginAttempts(0)
                .createdBy(username)
                .updatedBy(username)
                .roles(Set.of(citizenRole))
                .build();

        User saved = userRepository.save(user);
        UserResponse response = UserMapper.toUserResponse(saved);

        auditService.recordEvent(saved.getUsername(), DEFAULT_CITIZEN_ROLE, clientIp,
                "CITIZEN_REGISTERED", "USER", saved.getUserUuid(),
                null, Map.of("username", saved.getUsername(), "roles", response.getRoles()));

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResult refresh(String refreshToken, String clientIp) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new TokenValidationException("Refresh token is missing");
        }

        JwtTokenClaims claims;
        try {
            claims = jwtTokenProvider.parseAndValidate(refreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new TokenValidationException("Refresh token is invalid or expired");
        }

        if (!JwtTokenProvider.TOKEN_TYPE_REFRESH.equals(claims.getTokenType())) {
            throw new TokenValidationException("Presented token is not a refresh token");
        }
        if (tokenRevocationStore.isTokenRevoked(claims.getJti())) {
            throw new TokenValidationException("Refresh token has been revoked");
        }

        User user = userRepository.findByUserUuid(claims.getUserUuid())
                .orElseThrow(() -> new TokenValidationException("User associated with refresh token no longer exists"));

        if (!user.isActive() || user.isCurrentlyLocked(Instant.now())) {
            throw new InvalidCredentialsException("Account is inactive or locked");
        }

        // Rotate refresh token by revoking the old refresh JTI
        revokeClaim(claims);
        AuthResult result = issueTokens(user);

        auditService.recordEvent(user.getUsername(), primaryRole(user), clientIp,
                "TOKEN_REFRESHED", "USER", user.getUserUuid(),
                null, Map.of("previousRefreshJti", claims.getJti()));

        return result;
    }

    @Override
    public void logout(String accessToken, String refreshToken, String clientIp) {
        String actorId = "ANONYMOUS";
        String actorRole = "NONE";
        String resourceId = "SESSION";

        if (accessToken != null && !accessToken.isBlank()) {
            try {
                JwtTokenClaims accessClaims = jwtTokenProvider.parseAndValidate(accessToken);
                revokeClaim(accessClaims);
                actorId = accessClaims.getUsername() != null ? accessClaims.getUsername() : accessClaims.getUserUuid();
                actorRole = (accessClaims.getRoles() != null && !accessClaims.getRoles().isEmpty())
                        ? accessClaims.getRoles().get(0) : "NONE";
                resourceId = accessClaims.getUserUuid();
            } catch (JwtException | IllegalArgumentException ex) {
                log.debug("Access token already expired or invalid during logout: {}", ex.getMessage());
            }
        }

        if (refreshToken != null && !refreshToken.isBlank()) {
            try {
                JwtTokenClaims refreshClaims = jwtTokenProvider.parseAndValidate(refreshToken);
                revokeClaim(refreshClaims);
            } catch (JwtException | IllegalArgumentException ex) {
                log.debug("Refresh token already expired or invalid during logout: {}", ex.getMessage());
            }
        }

        auditService.recordEvent(actorId, actorRole, clientIp,
                "USER_LOGOUT", "USER", resourceId,
                null, Map.of("revoked", true));
    }

    private AuthResult issueTokens(User user) {
        UserResponse userResponse = UserMapper.toUserResponse(user);
        List<String> roles = userResponse.getRoles();
        List<String> permissions = userResponse.getPermissions();

        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getUserUuid(), user.getUsername(), user.getEmail(), roles, permissions);
        String refreshToken = jwtTokenProvider.generateRefreshToken(
                user.getUserUuid(), user.getUsername());

        AuthTokenResponse tokenResponse = AuthTokenResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresInSeconds(jwtProperties.getAccessTokenExpirationSeconds())
                .user(userResponse)
                .build();

        return new AuthResult(tokenResponse, refreshToken, jwtProperties.getRefreshTokenExpirationSeconds());
    }

    private java.util.Optional<User> findUserByIdentifier(String identifier) {
        if (identifier.contains("@")) {
            return userRepository.findByEmailIgnoreCase(identifier);
        }
        return userRepository.findByUsernameIgnoreCase(identifier);
    }

    private void revokeClaim(JwtTokenClaims claims) {
        if (claims.getJti() == null) {
            return;
        }
        Duration ttl = Duration.between(Instant.now(),
                claims.getExpiresAt() != null ? claims.getExpiresAt() : Instant.now().plus(Duration.ofMinutes(15)));
        if (!ttl.isNegative() && !ttl.isZero()) {
            tokenRevocationStore.revokeToken(claims.getJti(), ttl);
        }
    }

    private String primaryRole(User user) {
        return user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .findFirst()
                .orElse("NONE");
    }
}
