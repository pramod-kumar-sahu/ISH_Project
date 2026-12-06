package com.ish.eligibility.engine;

import com.ish.eligibility.dto.request.EvaluateEligibilityRequest;
import com.ish.eligibility.dto.response.FplGuidelineResponse;
import com.ish.eligibility.dto.response.ProgramDeterminationResponse;
import com.ish.eligibility.entity.ProgramType;

/**
 * Strategy contract for deterministic benefit program rule evaluation.
 */
public interface ProgramRuleEvaluator {

    ProgramType supportsProgram();

    ProgramDeterminationResponse evaluate(EvaluateEligibilityRequest request,
                                          FplGuidelineResponse fpl,
                                          String actorUsername);
}
