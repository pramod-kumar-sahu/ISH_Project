package com.ish.cases.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateSupportTicketRequest {

    @Size(max = 32)
    private String caseNumber;

    @NotBlank
    @Size(max = 40)
    private String category;

    @NotBlank
    @Size(max = 160)
    private String subject;

    @NotBlank
    @Size(max = 600)
    private String description;

    @Builder.Default
    @Size(max = 20)
    private String priority = "MEDIUM";
}
