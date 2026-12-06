package com.ish.eligibility.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateRuleConfigurationRequest {

    @NotNull(message = "Rule expression map is required")
    private Map<String, Object> ruleExpression;

    @NotBlank(message = "Description is required")
    @Size(max = 255)
    private String description;

    private LocalDate effectiveFrom;
}
