package com.ish.cases.controller;

import com.ish.cases.dto.request.CreateAppointmentRequest;
import com.ish.cases.dto.request.CreateCaseTaskRequest;
import com.ish.cases.dto.request.UpdateTaskStatusRequest;
import com.ish.cases.dto.response.AppointmentResponse;
import com.ish.cases.dto.response.CaseTaskResponse;
import com.ish.cases.entity.AppointmentStatus;
import com.ish.cases.service.CaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Tasks & Appointments", description = "Caseworker Workload Task Queue and Citizen Interview Scheduling")
public class TaskAndAppointmentController {

    private final CaseService caseService;

    @PostMapping("/tasks")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Create a workload task linked to a case")
    public ResponseEntity<CaseTaskResponse> createTask(@Valid @RequestBody CreateCaseTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(caseService.createTask(request));
    }

    @GetMapping("/tasks/my-queue")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "Retrieve open/in-progress task queue")
    public ResponseEntity<List<CaseTaskResponse>> getMyQueue() {
        return ResponseEntity.ok(caseService.getMyTaskQueue());
    }

    @GetMapping("/tasks/case/{caseNumber}")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List tasks for a specific case")
    public ResponseEntity<List<CaseTaskResponse>> getTasksForCase(@PathVariable String caseNumber) {
        return ResponseEntity.ok(caseService.getTasksForCase(caseNumber));
    }

    @PatchMapping("/tasks/{taskUuid}/status")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Update task status (OPEN, IN_PROGRESS, COMPLETED, CANCELLED)")
    public ResponseEntity<CaseTaskResponse> updateTaskStatus(
            @PathVariable String taskUuid,
            @Valid @RequestBody UpdateTaskStatusRequest request) {
        return ResponseEntity.ok(caseService.updateTaskStatus(taskUuid, request));
    }

    @PostMapping("/appointments")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Schedule an intake or recertification appointment")
    public ResponseEntity<AppointmentResponse> scheduleAppointment(@Valid @RequestBody CreateAppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(caseService.scheduleAppointment(request));
    }

    @GetMapping("/appointments/case/{caseNumber}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List scheduled appointments for a case")
    public ResponseEntity<List<AppointmentResponse>> getAppointmentsForCase(@PathVariable String caseNumber) {
        return ResponseEntity.ok(caseService.getAppointmentsForCase(caseNumber));
    }

    @PatchMapping("/appointments/{appointmentUuid}/status")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Update appointment attendance status")
    public ResponseEntity<AppointmentResponse> updateAppointmentStatus(
            @PathVariable String appointmentUuid,
            @RequestParam AppointmentStatus status) {
        return ResponseEntity.ok(caseService.updateAppointmentStatus(appointmentUuid, status));
    }
}
