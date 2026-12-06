package com.ish.cases.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaseNoteResponse {

    private String noteUuid;
    private String caseNumber;
    private String authorUsername;
    private String authorRole;
    private String noteType;
    private String content;
    private Instant createdAt;
}
