package com.ish.auth.service.impl;

import com.ish.auth.dto.request.CreateUserRequest;
import com.ish.auth.dto.request.UpdateUserRolesRequest;
import com.ish.auth.dto.request.UpdateUserStatusRequest;
import com.ish.auth.dto.response.RoleResponse;
import com.ish.auth.dto.response.SystemStatusResponse;
import com.ish.auth.dto.response.UserResponse;
import com.ish.auth.entity.Role;
import com.ish.auth.entity.User;
import com.ish.auth.mapper.UserMapper;
import com.ish.auth.repository.AuditLogRepository;
import com.ish.auth.repository.RoleRepository;
import com.ish.auth.repository.UserRepository;
import com.ish.auth.service.AuditService;
import com.ish.auth.service.UserManagementService;
import com.ish.common.dto.pagination.PagedResponse;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.DuplicateEntityException;
import com.ish.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserManagementServiceImpl implements UserManagementService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Value("${spring.application.name:auth-user-service}")
    private String applicationName;

    @Value("${spring.profiles.active:default}")
    private String activeProfile;

    @Value("${ish.redis.enabled:false}")
    private boolean redisEnabled;

    @Value("${ish.kafka.enabled:false}")
    private boolean kafkaEnabled;

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile(String userUuid) {
        User user = userRepository.findByUserUuid(userUuid)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userUuid", userUuid));
        return UserMapper.toUserResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> searchUsers(String search, String roleName, Boolean active, Pageable pageable) {
        Page<User> page = userRepository.searchUsers(search, roleName, active, pageable);
        return PagedResponse.<UserResponse>builder()
                .content(page.getContent().stream().map(UserMapper::toUserResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserByUuid(String userUuid) {
        User user = userRepository.findByUserUuid(userUuid)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userUuid", userUuid));
        return UserMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request, String actorUsername, String actorRole, String clientIp) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateEntityException("Username '" + username + "' already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEntityException("Email '" + email + "' already exists");
        }

        Set<Role> resolvedRoles = resolveValidRoles(request.getRoles());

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
                .createdBy(actorUsername)
                .updatedBy(actorUsername)
                .roles(resolvedRoles)
                .build();

        User saved = userRepository.save(user);
        UserResponse response = UserMapper.toUserResponse(saved);

        auditService.recordEvent(actorUsername, actorRole, clientIp,
                "USER_PROVISIONED", "USER", saved.getUserUuid(),
                null, Map.of("username", saved.getUsername(), "roles", response.getRoles()));

        return response;
    }

    @Override
    @Transactional
    public UserResponse updateUserRoles(String userUuid, UpdateUserRolesRequest request,
                                        String actorUsername, String actorRole, String clientIp) {
        User user = userRepository.findByUserUuid(userUuid)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userUuid", userUuid));

        List<String> previousRoles = UserMapper.extractRoleNames(user);
        Set<Role> newRoles = resolveValidRoles(request.getRoles());

        user.setRoles(newRoles);
        user.setUpdatedBy(actorUsername);
        User saved = userRepository.save(user);

        UserResponse response = UserMapper.toUserResponse(saved);
        auditService.recordEvent(actorUsername, actorRole, clientIp,
                "USER_ROLES_UPDATED", "USER", saved.getUserUuid(),
                Map.of("roles", previousRoles),
                Map.of("roles", response.getRoles()));

        return response;
    }

    @Override
    @Transactional
    public UserResponse updateUserStatus(String userUuid, UpdateUserStatusRequest request,
                                         String actorUsername, String actorRole, String clientIp) {
        User user = userRepository.findByUserUuid(userUuid)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userUuid", userUuid));

        if (user.getUsername().equalsIgnoreCase(actorUsername) && Boolean.FALSE.equals(request.getActive())) {
            throw new BusinessRuleViolationException("Administrators cannot deactivate their own active account");
        }

        Map<String, Object> previous = Map.of(
                "active", user.isActive(),
                "locked", user.isCurrentlyLocked(Instant.now()));

        user.setActive(request.getActive());
        if (request.isUnlockAccount()) {
            user.setFailedLoginAttempts(0);
            user.setAccountLockedUntil(null);
        }
        user.setUpdatedBy(actorUsername);

        User saved = userRepository.save(user);
        UserResponse response = UserMapper.toUserResponse(saved);

        auditService.recordEvent(actorUsername, actorRole, clientIp,
                "USER_STATUS_UPDATED", "USER", saved.getUserUuid(),
                previous,
                Map.of("active", response.isActive(), "locked", response.isLocked()));

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponse> listAllRoles() {
        return roleRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
                .map(UserMapper::toRoleResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SystemStatusResponse getSystemStatus() {
        List<User> allUsers = userRepository.findAll();
        long activeCount = allUsers.stream().filter(User::isActive).count();

        return SystemStatusResponse.builder()
                .serviceName(applicationName)
                .activeProfile(activeProfile)
                .redisRevocationEnabled(redisEnabled)
                .kafkaAuditEnabled(kafkaEnabled)
                .totalUsers(allUsers.size())
                .activeUsers(activeCount)
                .totalRoles(roleRepository.count())
                .totalAuditEvents(auditLogRepository.count())
                .checkedAt(Instant.now())
                .build();
    }

    private Set<Role> resolveValidRoles(Set<String> roleNames) {
        List<Role> found = roleRepository.findByNameIn(roleNames);
        if (found.size() != roleNames.size()) {
            Set<String> foundNames = new HashSet<>(found.stream().map(Role::getName).toList());
            List<String> missing = roleNames.stream().filter(r -> !foundNames.contains(r)).toList();
            throw new ResourceNotFoundException("Role", "name", String.join(",", missing));
        }
        return new HashSet<>(found);
    }
}
