-- =============================================================================
-- ISH Reporting & Executive Analytics Service - V3 Idempotent Consumer State
-- =============================================================================

CREATE TABLE IF NOT EXISTS processed_events (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    event_id        VARCHAR(36)   NOT NULL,
    topic           VARCHAR(150)  NOT NULL,
    consumer_group  VARCHAR(100)  NOT NULL,
    processed_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_analytics_processed_event (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
