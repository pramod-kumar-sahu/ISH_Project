package com.ish.auth.mapper;

import com.ish.auth.dto.response.AuditLogResponse;
import com.ish.auth.dto.response.RoleResponse;
import com.ish.auth.dto.response.UserResponse;
import com.ish.auth.entity.AuditLog;
import com.ish.auth.entity.Permission;
import com.ish.auth.entity.Role;
import com.ish.auth.entity.User;

import java.time.Instant;
import java.util.List;

/**
 * Stateless mapper converting auth domain entities to outbound DTOs.
 */
public final class UserMapper {

    private UserMapper() {}

    public static List<String> extractRoleNames(User user) {
        return user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .toList();
    }

    public static List<String> extractPermissionNames(User user) {
        return user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(Permission::getPermissionName)
                .distinct()
                .sorted()
                .toList();
    }

    public static UserResponse toUserResponse(User user) {
        Instant now = Instant.now();
        return UserResponse.builder()
                .userUuid(user.getUserUuid())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phoneNumber(user.getPhoneNumber())
                .active(user.isActive())
                .mfaEnabled(user.isMfaEnabled())
                .locked(user.isCurrentlyLocked(now))
                .accountLockedUntil(user.getAccountLockedUntil())
                .roles(extractRoleNames(user))
                .permissions(extractPermissionNames(user))
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    public static RoleResponse toRoleResponse(Role role) {
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(role.getPermissions().stream()
                        .map(Permission::getPermissionName)
                        .sorted()
                        .toList())
                .build();
    }

    public static AuditLogResponse toAuditLogResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .correlationId(log.getCorrelationId())
                .actorId(log.getActorId())
                .actorRole(log.getActorRole())
                .actorIp(log.getActorIp())
                .actionType(log.getActionType())
                .resourceType(log.getResourceType())
                .resourceId(log.getResourceId())
                .previousState(log.getPreviousState())
                .newState(log.getNewState())
                .timestamp(log.getTimestamp())
                .build();
    }
}
