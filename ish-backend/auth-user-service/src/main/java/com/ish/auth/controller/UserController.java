package com.ish.auth.controller;

import com.ish.auth.dto.request.CreateUserRequest;
import com.ish.auth.dto.request.UpdateUserRolesRequest;
import com.ish.auth.dto.request.UpdateUserStatusRequest;
import com.ish.auth.dto.response.UserResponse;
import com.ish.auth.service.UserManagementService;
import com.ish.common.dto.pagination.PagedResponse;
import com.ish.common.security.util.SecurityContextHelper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "User profile, staff provisioning, status, and RBAC assignment endpoints")
public class UserController {

    private final UserManagementService userManagementService;

    @GetMapping("/me")
    @Operation(summary = "Current User Profile", description = "Returns authenticated user's profile, roles, and permissions")
    public ResponseEntity<UserResponse> getCurrentUser() {
        String userUuid = SecurityContextHelper.getCurrentUserUuid();
        return ResponseEntity.ok(userManagementService.getCurrentUserProfile(userUuid));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_SYS_ADMIN', 'USER_ADMIN', 'USER_READ')")
    @Operation(summary = "Search Users", description = "Paginated and filterable list of platform users")
    public ResponseEntity<PagedResponse<UserResponse>> searchUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(userManagementService.searchUsers(search, role, active, pageable));
    }

    @GetMapping("/{userUuid}")
    @PreAuthorize("hasAnyAuthority('ROLE_SYS_ADMIN', 'USER_ADMIN', 'USER_READ')")
    @Operation(summary = "Get User By UUID")
    public ResponseEntity<UserResponse> getUserByUuid(@PathVariable String userUuid) {
        return ResponseEntity.ok(userManagementService.getUserByUuid(userUuid));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_SYS_ADMIN', 'USER_ADMIN')")
    @Operation(summary = "Provision User", description = "Creates a new staff or citizen user with specified RBAC roles")
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request,
            HttpServletRequest httpRequest) {

        UserResponse created = userManagementService.createUser(
                request,
                SecurityContextHelper.getCurrentUsername(),
                primaryActorRole(),
                resolveClientIp(httpRequest));

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{userUuid}")
                .buildAndExpand(created.getUserUuid())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{userUuid}/roles")
    @PreAuthorize("hasAnyAuthority('ROLE_SYS_ADMIN', 'ROLE_ASSIGN')")
    @Operation(summary = "Update User Roles", description = "Replaces assigned roles for a user and records audit history")
    public ResponseEntity<UserResponse> updateUserRoles(
            @PathVariable String userUuid,
            @Valid @RequestBody UpdateUserRolesRequest request,
            HttpServletRequest httpRequest) {

        UserResponse updated = userManagementService.updateUserRoles(
                userUuid,
                request,
                SecurityContextHelper.getCurrentUsername(),
                primaryActorRole(),
                resolveClientIp(httpRequest));

        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{userUuid}/status")
    @PreAuthorize("hasAnyAuthority('ROLE_SYS_ADMIN', 'USER_ADMIN')")
    @Operation(summary = "Update User Status", description = "Activates, deactivates, or unlocks a user account")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable String userUuid,
            @Valid @RequestBody UpdateUserStatusRequest request,
            HttpServletRequest httpRequest) {

        UserResponse updated = userManagementService.updateUserStatus(
                userUuid,
                request,
                SecurityContextHelper.getCurrentUsername(),
                primaryActorRole(),
                resolveClientIp(httpRequest));

        return ResponseEntity.ok(updated);
    }

    private String primaryActorRole() {
        return SecurityContextHelper.getCurrentUserRoles().stream()
                .filter(auth -> auth.startsWith("ROLE_"))
                .findFirst()
                .orElse("ROLE_USER");
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "0.0.0.0";
    }
}
