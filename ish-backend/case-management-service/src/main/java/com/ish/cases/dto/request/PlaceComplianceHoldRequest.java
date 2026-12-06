package com.ish.cases.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlaceComplianceHoldRequest {

    @NotBlank
    @Size(max = 32)
    private String caseNumber;

    @NotBlank
    @Size(max = 40)
    private String holdType;

    @NotBlank
    @Size(max = 500)
    private String reason;
}
