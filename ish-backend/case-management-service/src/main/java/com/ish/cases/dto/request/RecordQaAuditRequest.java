package com.ish.cases.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordQaAuditRequest {

    @NotBlank
    @Size(max = 32)
    private String caseNumber;

    @Min(0)
    @Max(100)
    private int accuracyScore;

    @Size(max = 80)
    private String defectCategory;

    @NotBlank
    @Size(max = 600)
    private String findings;
}
