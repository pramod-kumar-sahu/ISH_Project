package com.ish.eligibility.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RuleStepTrace {

    private String stepCode;
    private String description;
    private boolean passed;
    private String evaluatedValue;
    private String thresholdValue;
}
