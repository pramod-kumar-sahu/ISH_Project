package com.ish.verification.service.impl;

import com.ish.common.exception.ResourceNotFoundException;
import com.ish.verification.dto.request.TriggerVerificationRequest;
import com.ish.verification.dto.request.VerificationOverrideRequest;
import com.ish.verification.dto.response.VerificationCheckResponse;
import com.ish.verification.dto.response.VerificationReportResponse;
import com.ish.verification.entity.VerificationOutcome;
import com.ish.verification.entity.VerificationRequest;
import com.ish.verification.entity.VerificationRequestStatus;
import com.ish.verification.entity.VerificationResult;
import com.ish.verification.entity.VerificationType;
import com.ish.verification.event.VerificationCompletedEventPublisher;
import com.ish.verification.provider.AssetVerificationProvider;
import com.ish.verification.provider.IdentityVerificationProvider;
import com.ish.verification.provider.ProviderResponse;
import com.ish.verification.provider.WageVerificationProvider;
import com.ish.verification.repository.VerificationRequestRepository;
import com.ish.verification.service.VerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationServiceImpl implements VerificationService {

    private final VerificationRequestRepository requestRepository;
    private final IdentityVerificationProvider identityProvider;
    private final WageVerificationProvider wageProvider;
    private final AssetVerificationProvider assetProvider;
    private final VerificationCompletedEventPublisher eventPublisher;

    @Override
    @Transactional
    public VerificationReportResponse triggerVerifications(TriggerVerificationRequest request, String actorUsername) {
        String normalizedSsn = normalizeSsn(request.getSsn());
        String maskedSsn = maskSsn(normalizedSsn);
        String correlationId = resolveCorrelationId();

        ProviderResponse ssaResponse = identityProvider.verifyIdentity(
                maskedSsn, normalizedSsn, request.getApplicantName().trim(), request.isSimulateExternalFault());
        ProviderResponse wageResponse = wageProvider.verifyWages(
                maskedSsn, request.getDeclaredMonthlyIncome(), request.getEmployerName(), request.isSimulateExternalFault());
        ProviderResponse assetResponse = assetProvider.verifyAssets(
                maskedSsn, request.getDeclaredCountableAssets(), request.isSimulateExternalFault());

        saveVerificationRecord(request, maskedSsn, VerificationType.IDENTITY_SSA, ssaResponse, correlationId, actorUsername);
        saveVerificationRecord(request, maskedSsn, VerificationType.WAGE_CLEARINGHOUSE, wageResponse, correlationId, actorUsername);
        saveVerificationRecord(request, maskedSsn, VerificationType.ASSET_REGISTRY, assetResponse, correlationId, actorUsername);

        VerificationReportResponse report = buildReport(
                request.getApplicationNumber(),
                requestRepository.findByApplicationNumberOrderByRequestTimestampDesc(request.getApplicationNumber()));

        eventPublisher.publishVerificationCompleted(report);
        log.info("Completed verification suite for application {} (overallStatus={}, maxScore={})",
                request.getApplicationNumber(), report.getOverallStatus(), report.getMaxDiscrepancyScore());
        return report;
    }

    @Override
    @Transactional(readOnly = true)
    public VerificationReportResponse getVerificationReport(String applicationNumber) {
        List<VerificationRequest> requests = requestRepository
                .findByApplicationNumberOrderByRequestTimestampDesc(applicationNumber);
        if (requests.isEmpty()) {
            throw new ResourceNotFoundException("VerificationReport", "applicationNumber", applicationNumber);
        }
        return buildReport(applicationNumber, requests);
    }

    @Override
    @Transactional
    public VerificationCheckResponse overrideVerification(
            String requestUuid, VerificationOverrideRequest overrideReq, String actorUsername) {
        VerificationRequest verifReq = requestRepository.findByRequestUuid(requestUuid)
                .orElseThrow(() -> new ResourceNotFoundException("VerificationRequest", "requestUuid", requestUuid));

        VerificationResult result = verifReq.getResult();
        if (result == null) {
            throw new ResourceNotFoundException("VerificationResult", "requestUuid", requestUuid);
        }

        result.setVerificationOutcome(VerificationOutcome.OVERRIDDEN);
        result.setCaseworkerNotes(overrideReq.getJustification().trim());
        result.setOverriddenBy(actorUsername);
        result.setOverriddenAt(Instant.now());

        VerificationRequest saved = requestRepository.save(verifReq);
        log.info("Verification {} overridden by {} for application {}",
                requestUuid, actorUsername, saved.getApplicationNumber());
        return toCheckResponse(saved);
    }

    private void saveVerificationRecord(TriggerVerificationRequest req, String maskedSsn,
                                        VerificationType type, ProviderResponse providerResp,
                                        String correlationId, String actorUsername) {
        VerificationRequest verifReq = VerificationRequest.builder()
                .requestUuid(UUID.randomUUID().toString())
                .applicationNumber(req.getApplicationNumber().trim())
                .memberUuid(req.getMemberUuid().trim())
                .applicantName(req.getApplicantName().trim())
                .ssnMasked(maskedSsn)
                .verificationType(type)
                .requestTimestamp(Instant.now())
                .responseTimestamp(Instant.now())
                .status(providerResp.getRequestStatus())
                .retryCount(providerResp.getRequestStatus() == VerificationRequestStatus.TIMED_OUT ? 1 : 0)
                .correlationId(correlationId)
                .createdBy(actorUsername)
                .build();

        VerificationResult result = VerificationResult.builder()
                .request(verifReq)
                .discrepancyScore(providerResp.getDiscrepancyScore())
                .verificationOutcome(providerResp.getOutcome())
                .rawExternalResponse(providerResp.getRawResponseJson())
                .build();

        verifReq.setResult(result);
        requestRepository.save(verifReq);
    }

    private VerificationReportResponse buildReport(String applicationNumber, List<VerificationRequest> requests) {
        List<VerificationCheckResponse> checks = requests.stream()
                .map(this::toCheckResponse)
                .toList();

        BigDecimal maxScore = checks.stream()
                .map(VerificationCheckResponse::getDiscrepancyScore)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        boolean manualReview = checks.stream().anyMatch(c ->
                c.getOutcome() == VerificationOutcome.DISCREPANCY_FLAGGED
                        || c.getOutcome() == VerificationOutcome.PENDING_MANUAL_REVIEW
                        || c.getOutcome() == VerificationOutcome.FAILED);

        String overallStatus;
        if (checks.stream().anyMatch(c -> c.getOutcome() == VerificationOutcome.PENDING_MANUAL_REVIEW)) {
            overallStatus = "PENDING_MANUAL_REVIEW";
        } else if (checks.stream().anyMatch(c -> c.getOutcome() == VerificationOutcome.DISCREPANCY_FLAGGED)) {
            overallStatus = "DISCREPANCY_FLAGGED";
        } else if (checks.stream().anyMatch(c -> c.getOutcome() == VerificationOutcome.OVERRIDDEN)) {
            overallStatus = "VERIFIED_WITH_OVERRIDE";
        } else {
            overallStatus = "VERIFIED";
        }

        return VerificationReportResponse.builder()
                .applicationNumber(applicationNumber)
                .overallStatus(overallStatus)
                .maxDiscrepancyScore(maxScore)
                .manualReviewRequired(manualReview)
                .checks(checks)
                .build();
    }

    private VerificationCheckResponse toCheckResponse(VerificationRequest req) {
        VerificationResult res = req.getResult();
        return VerificationCheckResponse.builder()
                .requestUuid(req.getRequestUuid())
                .applicationNumber(req.getApplicationNumber())
                .memberUuid(req.getMemberUuid())
                .applicantName(req.getApplicantName())
                .ssnMasked(req.getSsnMasked())
                .verificationType(req.getVerificationType())
                .status(req.getStatus())
                .outcome(res != null ? res.getVerificationOutcome() : VerificationOutcome.FAILED)
                .discrepancyScore(res != null ? res.getDiscrepancyScore() : BigDecimal.ZERO)
                .rawExternalResponse(res != null ? res.getRawExternalResponse() : "{}")
                .caseworkerNotes(res != null ? res.getCaseworkerNotes() : null)
                .overriddenBy(res != null ? res.getOverriddenBy() : null)
                .overriddenAt(res != null ? res.getOverriddenAt() : null)
                .requestTimestamp(req.getRequestTimestamp())
                .responseTimestamp(req.getResponseTimestamp())
                .build();
    }

    private String normalizeSsn(String rawSsn) {
        String digits = rawSsn.replaceAll("[^0-9]", "");
        return digits.substring(0, 3) + "-" + digits.substring(3, 5) + "-" + digits.substring(5);
    }

    private String maskSsn(String normalizedSsn) {
        return "***-**-" + normalizedSsn.substring(7);
    }

    private String resolveCorrelationId() {
        String cid = MDC.get("correlationId");
        return (cid == null || cid.isBlank()) ? UUID.randomUUID().toString() : cid;
    }
}
