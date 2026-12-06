package com.ish.eligibility.service;

import com.ish.eligibility.dto.request.EvaluateEligibilityRequest;
import com.ish.eligibility.dto.response.EligibilityEvaluationResponse;
import com.ish.eligibility.dto.response.ProgramDeterminationResponse;

import java.util.List;

public interface EligibilityService {

    EligibilityEvaluationResponse evaluateOfficial(EvaluateEligibilityRequest request);

    EligibilityEvaluationResponse simulateWhatIf(EvaluateEligibilityRequest request);

    List<ProgramDeterminationResponse> getDeterminationsByApplicationNumber(String applicationNumber);
}
