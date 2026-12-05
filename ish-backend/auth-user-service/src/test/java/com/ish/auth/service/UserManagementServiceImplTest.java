package com.ish.auth.service;

import com.ish.auth.dto.request.CreateUserRequest;
import com.ish.auth.dto.request.UpdateUserRolesRequest;
import com.ish.auth.dto.request.UpdateUserStatusRequest;
import com.ish.auth.dto.response.UserResponse;
import com.ish.auth.entity.Role;
import com.ish.auth.entity.User;
import com.ish.auth.repository.AuditLogRepository;
import com.ish.auth.repository.RoleRepository;
import com.ish.auth.repository.UserRepository;
import com.ish.auth.service.impl.UserManagementServiceImpl;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserManagementServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private AuditService auditService;

    private UserManagementServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserManagementServiceImpl(
                userRepository, roleRepository, auditLogRepository,
                new BCryptPasswordEncoder(4), auditService);
    }

    @Test
    void createUserRejectsUnknownRole() {
        when(userRepository.existsByUsernameIgnoreCase("new.staff")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("staff@ish.test")).thenReturn(false);
        when(roleRepository.findByNameIn(Set.of("ROLE_UNKNOWN"))).thenReturn(List.of());

        CreateUserRequest req = CreateUserRequest.builder()
                .username("new.staff")
                .email("staff@ish.test")
                .password("StaffPass123!")
                .firstName("New")
                .lastName("Staff")
                .roles(Set.of("ROLE_UNKNOWN"))
                .build();

        assertThrows(ResourceNotFoundException.class, () ->
                service.createUser(req, "sys.admin", "ROLE_SYS_ADMIN", "127.0.0.1"));
    }

    @Test
    void updateUserRolesAuditsPreviousAndNewRoles() {
        Role caseworker = Role.builder().name("ROLE_CASEWORKER").description("CW").build();
        Role supervisor = Role.builder().name("ROLE_SUPERVISOR").description("Sup").build();
        User user = User.builder()
                .userUuid("uuid-bob")
                .username("worker.bob")
                .email("bob@ish.test")
                .passwordHash("hash")
                .firstName("Bob")
                .lastName("Smith")
                .active(true)
                .roles(Set.of(caseworker))
                .build();

        when(userRepository.findByUserUuid("uuid-bob")).thenReturn(Optional.of(user));
        when(roleRepository.findByNameIn(Set.of("ROLE_SUPERVISOR"))).thenReturn(List.of(supervisor));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse updated = service.updateUserRoles(
                "uuid-bob",
                new UpdateUserRolesRequest(Set.of("ROLE_SUPERVISOR")),
                "sys.admin", "ROLE_SYS_ADMIN", "127.0.0.1");

        assertEquals(List.of("ROLE_SUPERVISOR"), updated.getRoles());
        verify(auditService).recordEvent(eq("sys.admin"), eq("ROLE_SYS_ADMIN"), eq("127.0.0.1"),
                eq("USER_ROLES_UPDATED"), eq("USER"), eq("uuid-bob"), any(), any());
    }

    @Test
    void adminCannotDeactivateSelfAndCanUnlockOthers() {
        User self = User.builder()
                .userUuid("uuid-admin")
                .username("sys.admin")
                .email("admin@ish.test")
                .passwordHash("hash")
                .firstName("Sys")
                .lastName("Admin")
                .active(true)
                .roles(Set.of())
                .build();
        when(userRepository.findByUserUuid("uuid-admin")).thenReturn(Optional.of(self));

        assertThrows(BusinessRuleViolationException.class, () ->
                service.updateUserStatus("uuid-admin", new UpdateUserStatusRequest(false, false),
                        "sys.admin", "ROLE_SYS_ADMIN", "127.0.0.1"));

        User lockedUser = User.builder()
                .userUuid("uuid-locked")
                .username("locked.user")
                .email("locked@ish.test")
                .passwordHash("hash")
                .firstName("Locked")
                .lastName("User")
                .active(true)
                .failedLoginAttempts(5)
                .accountLockedUntil(Instant.now().plusSeconds(600))
                .roles(Set.of())
                .build();
        when(userRepository.findByUserUuid("uuid-locked")).thenReturn(Optional.of(lockedUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse unlocked = service.updateUserStatus(
                "uuid-locked", new UpdateUserStatusRequest(true, true),
                "sys.admin", "ROLE_SYS_ADMIN", "127.0.0.1");

        assertTrue(unlocked.isActive());
        assertFalse(unlocked.isLocked());
        assertEquals(0, lockedUser.getFailedLoginAttempts());
    }
}
