package com.ish.auth.controller;

import com.ish.auth.dto.response.RoleResponse;
import com.ish.auth.service.UserManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Tag(name = "Role-Based Access Control", description = "System role and permission catalog")
public class RoleController {

    private final UserManagementService userManagementService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_SYS_ADMIN', 'ROLE_SUPERVISOR', 'ROLE_READ')")
    @Operation(summary = "List All Roles & Permissions")
    public ResponseEntity<List<RoleResponse>> listRoles() {
        return ResponseEntity.ok(userManagementService.listAllRoles());
    }
}
