package com.ish.auth.controller;

import com.ish.auth.dto.request.LoginRequest;
import com.ish.auth.dto.request.RefreshTokenRequest;
import com.ish.auth.dto.request.RegisterRequest;
import com.ish.auth.dto.response.AuthTokenResponse;
import com.ish.auth.dto.response.UserResponse;
import com.ish.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "JWT login, citizen registration, token refresh, and revocation")
public class AuthController {

    public static final String REFRESH_COOKIE_NAME = "ish_refresh_token";

    private final AuthService authService;

    @Value("${ish.security.cookie.secure:false}")
    private boolean secureCookie;

    @PostMapping("/login")
    @Operation(summary = "Authenticate User", description = "Verifies credentials and issues JWT access token + HttpOnly refresh cookie")
    public ResponseEntity<AuthTokenResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        AuthService.AuthResult result = authService.login(request, resolveClientIp(httpRequest));
        ResponseCookie cookie = buildRefreshCookie(result.getRefreshToken(), result.getRefreshTokenMaxAgeSeconds());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.getTokenResponse());
    }

    @PostMapping("/register")
    @Operation(summary = "Register Citizen Account", description = "Self-service registration assigning ROLE_CITIZEN")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        UserResponse created = authService.registerCitizen(request, resolveClientIp(httpRequest));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/users/{uuid}")
                .buildAndExpand(created.getUserUuid())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh Access Token", description = "Exchanges a valid refresh cookie/token for a new access and refresh token pair")
    public ResponseEntity<AuthTokenResponse> refresh(
            @RequestBody(required = false) RefreshTokenRequest body,
            HttpServletRequest httpRequest) {

        String refreshToken = extractRefreshTokenFromCookie(httpRequest);
        if ((refreshToken == null || refreshToken.isBlank()) && body != null) {
            refreshToken = body.getRefreshToken();
        }

        AuthService.AuthResult result = authService.refresh(refreshToken, resolveClientIp(httpRequest));
        ResponseCookie cookie = buildRefreshCookie(result.getRefreshToken(), result.getRefreshTokenMaxAgeSeconds());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.getTokenResponse());
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout & Revoke Token", description = "Revokes active access/refresh token JTIs and clears refresh cookie")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        String accessToken = extractBearerToken(httpRequest);
        String refreshToken = extractRefreshTokenFromCookie(httpRequest);

        authService.logout(accessToken, refreshToken, resolveClientIp(httpRequest));
        ResponseCookie clearCookie = buildRefreshCookie("", 0);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                .build();
    }

    private ResponseCookie buildRefreshCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAgeSeconds)
                .build();
    }

    private String extractBearerToken(HttpServletRequest request) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }

    private String extractRefreshTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (REFRESH_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "0.0.0.0";
    }
}
