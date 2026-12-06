package com.ish.cases.dto.request;

import com.ish.cases.entity.CaseStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateCaseStatusRequest {

    @NotNull
    private CaseStatus newStatus;

    @NotBlank
    @Size(max = 500)
    private String reason;
}
