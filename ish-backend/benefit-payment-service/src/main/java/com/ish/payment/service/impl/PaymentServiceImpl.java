package com.ish.payment.service.impl;

import com.ish.common.dto.pagination.PagedResponse;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.DuplicateEntityException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.util.SecurityContextHelper;
import com.ish.payment.dto.request.IssueLedgerTransactionRequest;
import com.ish.payment.dto.request.ProvisionBenefitAccountRequest;
import com.ish.payment.dto.request.RunPayoutBatchRequest;
import com.ish.payment.dto.response.BenefitAccountResponse;
import com.ish.payment.dto.response.CitizenLedgerSummaryResponse;
import com.ish.payment.dto.response.PaymentTransactionResponse;
import com.ish.payment.dto.response.PayoutBatchResponse;
import com.ish.payment.entity.*;
import com.ish.payment.event.BenefitDisbursedEventPublisher;
import com.ish.payment.repository.BenefitAccountRepository;
import com.ish.payment.repository.PaymentTransactionRepository;
import com.ish.payment.repository.PayoutBatchRepository;
import com.ish.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final BenefitAccountRepository accountRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final PayoutBatchRepository batchRepository;
    private final BenefitDisbursedEventPublisher eventPublisher;

    @Override
    @Transactional
    public BenefitAccountResponse provisionAccount(ProvisionBenefitAccountRequest request) {
        String caseNo = request.getCaseNumber().trim();
        if (accountRepository.findByCaseNumber(caseNo).isPresent()) {
            throw new DuplicateEntityException("Benefit account already provisioned for case " + caseNo);
        }

        String syntheticLast4 = String.format("%04d", 1000 + RANDOM.nextInt(9000));
        BenefitAccount account = accountRepository.save(BenefitAccount.builder()
                .caseNumber(caseNo)
                .citizenUsername(request.getCitizenUsername().trim())
                .programType(request.getProgramType())
                .ebtCardLast4(syntheticLast4)
                .paymentChannel(request.getPaymentChannel() != null ? request.getPaymentChannel() : PaymentChannel.EBT_CARD)
                .monthlyAuthorized(request.getMonthlyAuthorized().setScale(2, RoundingMode.HALF_UP))
                .currentBalance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .accountStatus(AccountStatus.ACTIVE)
                .build());

        return toAccountResponse(account);
    }

    @Override
    @Transactional
    public BenefitAccountResponse updateAccountStatus(String caseNumber, AccountStatus status) {
        BenefitAccount account = findAccountOrThrow(caseNumber);
        account.setAccountStatus(status);
        return toAccountResponse(accountRepository.save(account));
    }

    @Override
    @Transactional
    public PaymentTransactionResponse postLedgerTransaction(IssueLedgerTransactionRequest request) {
        String idemKey = request.getIdempotencyKey().trim();
        Optional<PaymentTransaction> existing = transactionRepository.findByIdempotencyKey(idemKey);
        if (existing.isPresent()) {
            log.info("Idempotent replay detected for idempotencyKey={} on case={}", idemKey, request.getCaseNumber());
            return toTransactionResponse(existing.get(), true);
        }

        BenefitAccount account = findAccountOrThrow(request.getCaseNumber());
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Cannot post ledger entry on non-ACTIVE benefit account " + account.getCaseNumber()
                            + " (status=" + account.getAccountStatus() + ")");
        }

        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        LedgerEntryType entryType = request.getEntryType() != null ? request.getEntryType() : LedgerEntryType.CREDIT_ISSUED;
        BigDecimal nextBalance;

        if (entryType == LedgerEntryType.CREDIT_ISSUED || entryType == LedgerEntryType.ADJUSTMENT_CREDIT) {
            nextBalance = account.getCurrentBalance().add(amount);
        } else {
            if (account.getCurrentBalance().compareTo(amount) < 0) {
                throw new BusinessRuleViolationException(
                        "Insufficient EBT ledger balance for case " + account.getCaseNumber()
                                + " (available=$" + account.getCurrentBalance() + ", requested=$" + amount + ")");
            }
            nextBalance = account.getCurrentBalance().subtract(amount);
        }

        account.setCurrentBalance(nextBalance.setScale(2, RoundingMode.HALF_UP));
        accountRepository.save(account);

        String actor = currentUsername();
        PaymentTransaction txn = transactionRepository.save(PaymentTransaction.builder()
                .idempotencyKey(idemKey)
                .caseNumber(account.getCaseNumber())
                .citizenUsername(account.getCitizenUsername())
                .programType(account.getProgramType())
                .entryType(entryType)
                .amount(amount)
                .balanceAfter(account.getCurrentBalance())
                .paymentChannel(account.getPaymentChannel())
                .billingPeriod(request.getBillingPeriod().trim())
                .referenceCode(request.getReferenceCode())
                .authorizedBy(actor)
                .build());

        eventPublisher.publishDisbursement(txn);
        log.info("Posted {} ${} on case {} (balanceAfter=${}, idemKey={})",
                entryType, amount, account.getCaseNumber(), account.getCurrentBalance(), idemKey);
        return toTransactionResponse(txn, false);
    }

    @Override
    @Transactional
    public PayoutBatchResponse runMonthlyPayoutBatch(RunPayoutBatchRequest request) {
        int processed = 0;
        BigDecimal totalDisbursed = BigDecimal.ZERO;
        String period = request.getBillingPeriod().trim();
        int page = 0;
        Page<BenefitAccount> slice;

        do {
            slice = accountRepository.findByProgramTypeAndAccountStatus(
                    request.getProgramType(), AccountStatus.ACTIVE, PageRequest.of(page, 500));
            for (BenefitAccount account : slice.getContent()) {
                if (account.getMonthlyAuthorized().signum() <= 0) {
                    continue;
                }
                String batchIdemKey = "BATCH-" + account.getCaseNumber() + "-" + period;
                if (transactionRepository.findByIdempotencyKey(batchIdemKey).isPresent()) {
                    continue;
                }

                PaymentTransactionResponse txnResp = postLedgerTransaction(IssueLedgerTransactionRequest.builder()
                        .caseNumber(account.getCaseNumber())
                        .idempotencyKey(batchIdemKey)
                        .entryType(LedgerEntryType.CREDIT_ISSUED)
                        .amount(account.getMonthlyAuthorized())
                        .billingPeriod(period)
                        .referenceCode("MONTHLY_BATCH_" + period)
                        .build());

                processed++;
                totalDisbursed = totalDisbursed.add(txnResp.getAmount());
            }
            page++;
        } while (slice.hasNext());

        String batchNumber = String.format("BATCH-%d-%05d", LocalDate.now().getYear(), 10000 + RANDOM.nextInt(90000));
        PayoutBatch batch = batchRepository.save(PayoutBatch.builder()
                .batchNumber(batchNumber)
                .programType(request.getProgramType())
                .billingPeriod(period)
                .totalCasesProcessed(processed)
                .totalAmountDisbursed(totalDisbursed.setScale(2, RoundingMode.HALF_UP))
                .executedBy(currentUsername())
                .status("COMPLETED")
                .build());

        return toBatchResponse(batch);
    }

    @Override
    @Transactional(readOnly = true)
    public CitizenLedgerSummaryResponse getMyLedgerSummary() {
        String citizen = currentUsername();
        List<BenefitAccountResponse> accounts = accountRepository.findByCitizenUsernameOrderByCreatedAtDesc(citizen)
                .stream()
                .map(this::toAccountResponse)
                .toList();

        BigDecimal totalBalance = accounts.stream()
                .map(BenefitAccountResponse::getCurrentBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<PaymentTransactionResponse> txns = transactionRepository
                .findByCitizenUsernameOrderByCreatedAtDesc(citizen, PageRequest.of(0, 50))
                .getContent()
                .stream()
                .map(t -> toTransactionResponse(t, false))
                .toList();

        return CitizenLedgerSummaryResponse.builder()
                .citizenUsername(citizen)
                .totalAvailableBalance(totalBalance)
                .accounts(accounts)
                .recentTransactions(txns)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getTransactionsByCase(String caseNumber) {
        BenefitAccount account = findAccountOrThrow(caseNumber);
        assertCaseLedgerAccess(account, caseNumber);

        return transactionRepository.findByCaseNumberOrderByCreatedAtDesc(account.getCaseNumber())
                .stream()
                .map(t -> toTransactionResponse(t, false))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PaymentTransactionResponse> getTransactionsByCasePaged(String caseNumber, int page, int size) {
        BenefitAccount account = findAccountOrThrow(caseNumber);
        assertCaseLedgerAccess(account, caseNumber);

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        Page<PaymentTransaction> slice = transactionRepository.findByCaseNumberOrderByCreatedAtDesc(
                account.getCaseNumber(), PageRequest.of(safePage, safeSize));

        return PagedResponse.<PaymentTransactionResponse>builder()
                .content(slice.getContent().stream().map(t -> toTransactionResponse(t, false)).toList())
                .pageNumber(slice.getNumber())
                .pageSize(slice.getSize())
                .totalElements(slice.getTotalElements())
                .totalPages(slice.getTotalPages())
                .first(slice.isFirst())
                .last(slice.isLast())
                .build();
    }

    private void assertCaseLedgerAccess(BenefitAccount account, String caseNumber) {
        boolean isStaff = SecurityContextHelper.hasRole("ROLE_FINANCE_OFFICER")
                || SecurityContextHelper.hasRole("ROLE_CASEWORKER")
                || SecurityContextHelper.hasRole("ROLE_SUPERVISOR")
                || SecurityContextHelper.hasRole("ROLE_QA_AUDITOR")
                || SecurityContextHelper.hasRole("ROLE_SYS_ADMIN");

        if (!isStaff && !currentUsername().equalsIgnoreCase(account.getCitizenUsername())) {
            throw new AccessDeniedException("You do not have permission to view ledger for case " + caseNumber);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<BenefitAccountResponse> getAllAccounts() {
        return accountRepository.findAll().stream().map(this::toAccountResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PayoutBatchResponse> getBatchHistory() {
        return batchRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toBatchResponse).toList();
    }

    private BenefitAccount findAccountOrThrow(String caseNumber) {
        return accountRepository.findByCaseNumber(caseNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitAccount", "caseNumber", caseNumber));
    }

    private String currentUsername() {
        String u = SecurityContextHelper.getCurrentUsername();
        return u != null ? u : "SYSTEM";
    }

    private BenefitAccountResponse toAccountResponse(BenefitAccount a) {
        return BenefitAccountResponse.builder()
                .accountUuid(a.getAccountUuid())
                .caseNumber(a.getCaseNumber())
                .citizenUsername(a.getCitizenUsername())
                .programType(a.getProgramType())
                .ebtCardLast4(a.getEbtCardLast4())
                .paymentChannel(a.getPaymentChannel())
                .monthlyAuthorized(a.getMonthlyAuthorized())
                .currentBalance(a.getCurrentBalance())
                .accountStatus(a.getAccountStatus())
                .updatedAt(a.getUpdatedAt())
                .build();
    }

    private PaymentTransactionResponse toTransactionResponse(PaymentTransaction t, boolean replay) {
        return PaymentTransactionResponse.builder()
                .transactionUuid(t.getTransactionUuid())
                .idempotencyKey(t.getIdempotencyKey())
                .caseNumber(t.getCaseNumber())
                .citizenUsername(t.getCitizenUsername())
                .programType(t.getProgramType())
                .entryType(t.getEntryType())
                .amount(t.getAmount())
                .balanceAfter(t.getBalanceAfter())
                .paymentChannel(t.getPaymentChannel())
                .billingPeriod(t.getBillingPeriod())
                .status(t.getStatus())
                .referenceCode(t.getReferenceCode())
                .authorizedBy(t.getAuthorizedBy())
                .idempotentReplay(replay)
                .createdAt(t.getCreatedAt())
                .build();
    }

    private PayoutBatchResponse toBatchResponse(PayoutBatch b) {
        return PayoutBatchResponse.builder()
                .batchUuid(b.getBatchUuid())
                .batchNumber(b.getBatchNumber())
                .programType(b.getProgramType())
                .billingPeriod(b.getBillingPeriod())
                .totalCasesProcessed(b.getTotalCasesProcessed())
                .totalAmountDisbursed(b.getTotalAmountDisbursed())
                .executedBy(b.getExecutedBy())
                .status(b.getStatus())
                .createdAt(b.getCreatedAt())
                .build();
    }
}
