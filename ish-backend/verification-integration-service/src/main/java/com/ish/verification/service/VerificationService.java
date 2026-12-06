package com.ish.verification.service;

import com.ish.verification.dto.request.TriggerVerificationRequest;
import com.ish.verification.dto.request.VerificationOverrideRequest;
import com.ish.verification.dto.response.VerificationCheckResponse;
import com.ish.verification.dto.response.VerificationReportResponse;

public interface VerificationService {

    VerificationReportResponse triggerVerifications(TriggerVerificationRequest request, String actorUsername);

    VerificationReportResponse getVerificationReport(String applicationNumber);

    VerificationCheckResponse overrideVerification(String requestUuid, VerificationOverrideRequest request, String actorUsername);
}
