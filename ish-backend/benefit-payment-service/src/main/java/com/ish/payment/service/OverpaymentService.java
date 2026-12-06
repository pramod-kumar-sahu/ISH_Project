package com.ish.payment.service;

import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.util.SecurityContextHelper;
import com.ish.payment.dto.request.CreateOverpaymentClaimRequest;
import com.ish.payment.dto.request.IssueLedgerTransactionRequest;
import com.ish.payment.dto.request.RecoupOverpaymentRequest;
import com.ish.payment.dto.response.OverpaymentClaimResponse;
import com.ish.payment.dto.response.PaymentTransactionResponse;
import com.ish.payment.entity.BenefitAccount;
import com.ish.payment.entity.LedgerEntryType;
import com.ish.payment.entity.OverpaymentClaim;
import com.ish.payment.repository.BenefitAccountRepository;
import com.ish.payment.repository.OverpaymentClaimRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OverpaymentService {

    private final OverpaymentClaimRepository claimRepository;
    private final BenefitAccountRepository accountRepository;
    private final PaymentService paymentService;

    @Transactional
    public OverpaymentClaimResponse createClaim(CreateOverpaymentClaimRequest request) {
        BenefitAccount account = accountRepository.findByCaseNumber(request.getCaseNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitAccount", "caseNumber", request.getCaseNumber()));

        BigDecimal total = request.getOverpaidAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal cap = request.getMonthlyRecoupmentCap() != null
                ? request.getMonthlyRecoupmentCap().setScale(2, RoundingMode.HALF_UP)
                : total.multiply(new BigDecimal("0.10")).max(new BigDecimal("10.00")).setScale(2, RoundingMode.HALF_UP);

        OverpaymentClaim claim = claimRepository.save(OverpaymentClaim.builder()
                .caseNumber(account.getCaseNumber())
                .citizenUsername(account.getCitizenUsername())
                .overpaymentReason(request.getOverpaymentReason())
                .originalOverpaidAmount(total)
                .remainingBalance(total)
                .monthlyRecoupmentCap(cap)
                .claimStatus("OPEN")
                .createdBy(SecurityContextHelper.getCurrentUsername() != null ? SecurityContextHelper.getCurrentUsername() : "SYSTEM")
                .build());

        return toResponse(claim);
    }

    @Transactional
    public OverpaymentClaimResponse executeRecoupment(String claimUuid, RecoupOverpaymentRequest request) {
        OverpaymentClaim claim = claimRepository.findByClaimUuid(claimUuid)
                .orElseThrow(() -> new ResourceNotFoundException("OverpaymentClaim", "claimUuid", claimUuid));

        if ("PAID_IN_FULL".equals(claim.getClaimStatus()) || "WAIVED".equals(claim.getClaimStatus())) {
            throw new BusinessRuleViolationException("Overpayment claim " + claimUuid + " is already settled (" + claim.getClaimStatus() + ")");
        }

        BigDecimal amount = request.getRecoupAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(claim.getMonthlyRecoupmentCap()) > 0) {
            throw new BusinessRuleViolationException(
                    "Recoupment amount $" + amount + " exceeds statutory monthly recoupment cap $" + claim.getMonthlyRecoupmentCap());
        }
        if (amount.compareTo(claim.getRemainingBalance()) > 0) {
            amount = claim.getRemainingBalance();
        }

        PaymentTransactionResponse txn = paymentService.postLedgerTransaction(IssueLedgerTransactionRequest.builder()
                .caseNumber(claim.getCaseNumber())
                .idempotencyKey(request.getIdempotencyKey())
                .entryType(LedgerEntryType.RECOUPMENT_DEBIT)
                .amount(amount)
                .billingPeriod(request.getBillingPeriod())
                .referenceCode("RECOUP_" + claim.getClaimUuid().substring(0, 8))
                .build());

        if (!txn.isIdempotentReplay()) {
            BigDecimal nextRemaining = claim.getRemainingBalance().subtract(amount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            claim.setRemainingBalance(nextRemaining);
            claim.setClaimStatus(nextRemaining.signum() == 0 ? "PAID_IN_FULL" : "RECOVERING");
            claimRepository.save(claim);
        }

        return toResponse(claim);
    }

    @Transactional(readOnly = true)
    public List<OverpaymentClaimResponse> getMyClaims() {
        String user = SecurityContextHelper.getCurrentUsername();
        return claimRepository.findByCitizenUsernameOrderByCreatedAtDesc(user)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OverpaymentClaimResponse> listAllClaims() {
        return claimRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toResponse).toList();
    }

    private OverpaymentClaimResponse toResponse(OverpaymentClaim c) {
        return OverpaymentClaimResponse.builder()
                .claimUuid(c.getClaimUuid())
                .caseNumber(c.getCaseNumber())
                .citizenUsername(c.getCitizenUsername())
                .overpaymentReason(c.getOverpaymentReason())
                .originalOverpaidAmount(c.getOriginalOverpaidAmount())
                .remainingBalance(c.getRemainingBalance())
                .monthlyRecoupmentCap(c.getMonthlyRecoupmentCap())
                .claimStatus(c.getClaimStatus())
                .createdBy(c.getCreatedBy())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
