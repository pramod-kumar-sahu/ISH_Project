package com.ish.intake.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubmitApplicationRequest {

    @AssertTrue(message = "Applicant attestation must be accepted before submission")
    private boolean attestationAccepted;

    @NotBlank(message = "Electronic signature is required")
    private String electronicSignature;

    private boolean duplicateOverride = false;
}
