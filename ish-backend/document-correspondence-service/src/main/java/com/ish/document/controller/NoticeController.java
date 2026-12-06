package com.ish.document.controller;

import com.ish.document.dto.request.DispatchNoticeRequest;
import com.ish.document.dto.response.CorrespondenceNoticeResponse;
import com.ish.document.service.DocumentCorrespondenceService;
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
@RequestMapping("/api/v1/notices")
@RequiredArgsConstructor
@Tag(name = "Official Notices", description = "Multi-channel Correspondence Dispatch & Citizen Portal Inbox")
public class NoticeController {

    private final DocumentCorrespondenceService correspondenceService;

    @PostMapping("/dispatch")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Render template and dispatch an official notice to citizen inbox / email / SMS")
    public ResponseEntity<CorrespondenceNoticeResponse> dispatch(@Valid @RequestBody DispatchNoticeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(correspondenceService.dispatchNotice(request));
    }

    @GetMapping("/my-inbox")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve authenticated citizen's official notice inbox")
    public ResponseEntity<List<CorrespondenceNoticeResponse>> myInbox() {
        return ResponseEntity.ok(correspondenceService.getMyInboxNotices());
    }

    @PatchMapping("/{noticeUuid}/read")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mark an inbox notice as READ")
    public ResponseEntity<CorrespondenceNoticeResponse> markRead(@PathVariable String noticeUuid) {
        return ResponseEntity.ok(correspondenceService.markNoticeRead(noticeUuid));
    }
}
