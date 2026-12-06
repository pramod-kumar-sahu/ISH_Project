package com.ish.cases.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupervisorApprovalRequest {

    @Builder.Default
    private boolean approved = true;

    @NotBlank(message = "Supervisor decision notes are required")
    @Size(max = 500)
    private String notes;
}
