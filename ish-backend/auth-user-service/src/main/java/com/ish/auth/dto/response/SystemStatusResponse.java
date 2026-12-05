package com.ish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemStatusResponse {
    private String serviceName;
    private String activeProfile;
    private boolean redisRevocationEnabled;
    private boolean kafkaAuditEnabled;
    private long totalUsers;
    private long activeUsers;
    private long totalRoles;
    private long totalAuditEvents;
    private Instant checkedAt;
}
