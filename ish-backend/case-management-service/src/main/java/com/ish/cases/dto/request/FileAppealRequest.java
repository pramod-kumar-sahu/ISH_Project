package com.ish.cases.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileAppealRequest {

    @NotBlank
    @Size(max = 32)
    private String caseNumber;

    @NotBlank
    @Size(max = 120)
    private String disputedDecision;

    @NotBlank
    @Size(max = 500)
    private String appealReason;
}
