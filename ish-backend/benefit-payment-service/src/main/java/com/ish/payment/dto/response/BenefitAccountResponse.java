package com.ish.payment.dto.response;

import com.ish.payment.entity.AccountStatus;
import com.ish.payment.entity.PaymentChannel;
import com.ish.payment.entity.ProgramType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenefitAccountResponse {

    private String accountUuid;
    private String caseNumber;
    private String citizenUsername;
    private ProgramType programType;
    private String ebtCardLast4;
    private PaymentChannel paymentChannel;
    private BigDecimal monthlyAuthorized;
    private BigDecimal currentBalance;
    private AccountStatus accountStatus;
    private Instant updatedAt;
}
