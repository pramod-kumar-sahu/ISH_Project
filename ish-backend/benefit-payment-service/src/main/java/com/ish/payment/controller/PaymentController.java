package com.ish.payment.controller;

import com.ish.payment.dto.request.IssueLedgerTransactionRequest;
import com.ish.payment.dto.request.ProvisionBenefitAccountRequest;
import com.ish.payment.dto.request.RunPayoutBatchRequest;
import com.ish.payment.dto.response.BenefitAccountResponse;
import com.ish.payment.dto.response.CitizenLedgerSummaryResponse;
import com.ish.payment.dto.response.PaymentTransactionResponse;
import com.ish.payment.dto.response.PayoutBatchResponse;
import com.ish.payment.entity.AccountStatus;
import com.ish.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Benefit Payments & EBT Ledger", description = "Double-entry EBT ledger, idempotent issuance, and monthly payout batches")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/health")
    @Operation(summary = "Service health check")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "benefit-payment-service",
                "status", "UP",
                "timestamp", Instant.now().toString()
        ));
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','CASEWORKER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Provision an EBT / Direct-Deposit Benefit Account for an active case")
    public ResponseEntity<BenefitAccountResponse> provisionAccount(
            @Valid @RequestBody ProvisionBenefitAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.provisionAccount(request));
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','CASEWORKER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List all provisioned benefit accounts")
    public ResponseEntity<List<BenefitAccountResponse>> listAccounts() {
        return ResponseEntity.ok(paymentService.getAllAccounts());
    }

    @PatchMapping("/accounts/{caseNumber}/status")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Freeze, reactivate, or close a benefit account")
    public ResponseEntity<BenefitAccountResponse> updateAccountStatus(
            @PathVariable String caseNumber,
            @RequestParam AccountStatus status) {
        return ResponseEntity.ok(paymentService.updateAccountStatus(caseNumber, status));
    }

    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Post an idempotent credit or debit transaction on the double-entry EBT ledger")
    public ResponseEntity<PaymentTransactionResponse> postTransaction(
            @Valid @RequestBody IssueLedgerTransactionRequest request) {
        return ResponseEntity.ok(paymentService.postLedgerTransaction(request));
    }

    @PostMapping("/batches/run")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','SUPERVISOR','SYS_ADMIN')")
    @Operation(summary = "Execute an idempotent monthly payout batch for all active accounts in a program")
    public ResponseEntity<PayoutBatchResponse> runBatch(@Valid @RequestBody RunPayoutBatchRequest request) {
        return ResponseEntity.ok(paymentService.runMonthlyPayoutBatch(request));
    }

    @GetMapping("/batches")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','SUPERVISOR','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "List executed payout batch audit log")
    public ResponseEntity<List<PayoutBatchResponse>> getBatches() {
        return ResponseEntity.ok(paymentService.getBatchHistory());
    }

    @GetMapping("/my-ledger")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "View authenticated citizen's EBT balance, accounts, and transaction statement")
    public ResponseEntity<CitizenLedgerSummaryResponse> getMyLedger() {
        return ResponseEntity.ok(paymentService.getMyLedgerSummary());
    }

    @GetMapping("/case/{caseNumber}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve ledger transactions for a specific case")
    public ResponseEntity<List<PaymentTransactionResponse>> getByCase(@PathVariable String caseNumber) {
        return ResponseEntity.ok(paymentService.getTransactionsByCase(caseNumber));
    }

    @GetMapping("/case/{caseNumber}/paged")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve paginated ledger transactions for a specific case")
    public ResponseEntity<com.ish.common.dto.pagination.PagedResponse<PaymentTransactionResponse>> getByCasePaged(
            @PathVariable String caseNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(paymentService.getTransactionsByCasePaged(caseNumber, page, size));
    }
}
