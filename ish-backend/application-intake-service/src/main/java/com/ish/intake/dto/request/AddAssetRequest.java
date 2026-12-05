package com.ish.intake.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddAssetRequest {

    @NotBlank(message = "Member UUID is required")
    private String memberUuid;

    @NotBlank(message = "Asset type is required")
    @Size(max = 50)
    private String assetType;

    @Size(max = 150)
    private String institutionName;

    @NotNull(message = "Countable value is required")
    @DecimalMin(value = "0.00", message = "Countable value cannot be negative")
    private BigDecimal countableValue;

    private boolean exempt = false;
}
