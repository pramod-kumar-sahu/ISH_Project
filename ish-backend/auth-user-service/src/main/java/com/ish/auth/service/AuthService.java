package com.ish.auth.service;

import com.ish.auth.dto.request.LoginRequest;
import com.ish.auth.dto.request.RegisterRequest;
import com.ish.auth.dto.response.AuthTokenResponse;
import com.ish.auth.dto.response.UserResponse;
import lombok.Value;

public interface AuthService {

    AuthResult login(LoginRequest request, String clientIp);

    UserResponse registerCitizen(RegisterRequest request, String clientIp);

    AuthResult refresh(String refreshToken, String clientIp);

    void logout(String accessToken, String refreshToken, String clientIp);

    @Value
    class AuthResult {
        AuthTokenResponse tokenResponse;
        String refreshToken;
        long refreshTokenMaxAgeSeconds;
    }
}
