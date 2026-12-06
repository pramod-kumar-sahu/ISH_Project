package com.ish.payment.service;

import com.ish.common.dto.pagination.PagedResponse;
import com.ish.payment.dto.request.IssueLedgerTransactionRequest;
import com.ish.payment.dto.request.ProvisionBenefitAccountRequest;
import com.ish.payment.dto.request.RunPayoutBatchRequest;
import com.ish.payment.dto.response.BenefitAccountResponse;
import com.ish.payment.dto.response.CitizenLedgerSummaryResponse;
import com.ish.payment.dto.response.PaymentTransactionResponse;
import com.ish.payment.dto.response.PayoutBatchResponse;
import com.ish.payment.entity.AccountStatus;

import java.util.List;

public interface PaymentService {

    BenefitAccountResponse provisionAccount(ProvisionBenefitAccountRequest request);

    BenefitAccountResponse updateAccountStatus(String caseNumber, AccountStatus status);

    PaymentTransactionResponse postLedgerTransaction(IssueLedgerTransactionRequest request);

    PayoutBatchResponse runMonthlyPayoutBatch(RunPayoutBatchRequest request);

    CitizenLedgerSummaryResponse getMyLedgerSummary();

    List<PaymentTransactionResponse> getTransactionsByCase(String caseNumber);

    PagedResponse<PaymentTransactionResponse> getTransactionsByCasePaged(String caseNumber, int page, int size);

    List<BenefitAccountResponse> getAllAccounts();

    List<PayoutBatchResponse> getBatchHistory();
}
