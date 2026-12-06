package com.ish.verification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerificationOverrideRequest {

    @NotBlank(message = "Caseworker justification is required to override verification outcome")
    @Size(min = 10, max = 1000, message = "Justification must be between 10 and 1000 characters")
    private String justification;
}
