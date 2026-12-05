package com.ish.auth.controller;

import com.ish.auth.dto.response.SystemStatusResponse;
import com.ish.auth.service.UserManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Tag(name = "System Administration", description = "Administrative telemetry and operational configuration summary")
public class AdminConfigController {

    private final UserManagementService userManagementService;

    @GetMapping("/system-status")
    @PreAuthorize("hasAnyAuthority('ROLE_SYS_ADMIN', 'CONFIG_READ')")
    @Operation(summary = "Platform Security & Auth Administration Summary")
    public ResponseEntity<SystemStatusResponse> getSystemStatus() {
        return ResponseEntity.ok(userManagementService.getSystemStatus());
    }
}
