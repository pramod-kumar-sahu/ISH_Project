package com.ish.payment.dto.request;

import com.ish.payment.entity.ProgramType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RunPayoutBatchRequest {

    @NotNull
    private ProgramType programType;

    @NotBlank
    @Size(max = 20)
    private String billingPeriod;
}
