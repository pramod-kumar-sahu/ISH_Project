package com.ish.common.events;

/**
 * Standardized Kafka topic constants across the ISH ecosystem.
 */
public final class EventTopics {

    private EventTopics() {}

    public static final String APP_SUBMITTED = "ish.app.application.submitted.v1";
    public static final String VERIF_COMPLETED = "ish.verif.verification.completed.v1";
    public static final String RULES_DETERMINED = "ish.rules.eligibility.determined.v1";
    public static final String CASE_CERTIFIED = "ish.case.case.certified.v1";
    public static final String BENEFIT_DISBURSED = "ish.pay.benefit.disbursed.v1";
    public static final String CHANGE_REPORTED = "ish.case.change.reported.v1";
    public static final String AUDIT_SECURITY = "ish.audit.security.event.v1";

    // Dead Letter Queues
    public static final String APP_SUBMITTED_DLQ = "ish.app.application.submitted.v1.DLQ";
    public static final String VERIF_COMPLETED_DLQ = "ish.verif.verification.completed.v1.DLQ";
    public static final String RULES_DETERMINED_DLQ = "ish.rules.eligibility.determined.v1.DLQ";
}
