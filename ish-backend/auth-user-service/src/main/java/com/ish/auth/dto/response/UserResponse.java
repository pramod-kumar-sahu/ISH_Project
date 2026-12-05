package com.ish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private String userUuid;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;
    private boolean active;
    private boolean mfaEnabled;
    private boolean locked;
    private Instant accountLockedUntil;
    private List<String> roles;
    private List<String> permissions;
    private Instant createdAt;
    private Instant updatedAt;
}
