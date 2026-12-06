package com.ish.eligibility.dto.response;

import com.ish.eligibility.entity.ProgramType;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RuleConfigurationResponse {

    private Long id;
    private String ruleKey;
    private ProgramType programType;
    private int versionNumber;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private Map<String, Object> ruleExpression;
    private String description;
    private boolean active;
    private String createdByUserId;
    private Instant updatedAt;
}
