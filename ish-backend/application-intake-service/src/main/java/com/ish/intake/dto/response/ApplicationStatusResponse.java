package com.ish.intake.dto.response;

import com.ish.intake.entity.ApplicationStatus;
import com.ish.intake.entity.DuplicateCheckStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationStatusResponse {
    private String applicationNumber;
    private ApplicationStatus status;
    private boolean expedited;
    private DuplicateCheckStatus duplicateCheckStatus;
    private List<String> programsRequested;
    private Instant submissionTimestamp;
    private LocalDate statutoryDeadlineDate;
    private Instant lastUpdatedAt;
}
