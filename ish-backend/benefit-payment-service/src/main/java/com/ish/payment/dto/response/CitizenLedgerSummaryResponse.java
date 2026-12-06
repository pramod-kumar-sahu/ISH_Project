package com.ish.payment.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CitizenLedgerSummaryResponse {

    private String citizenUsername;
    private BigDecimal totalAvailableBalance;
    private List<BenefitAccountResponse> accounts;
    private List<PaymentTransactionResponse> recentTransactions;
}
