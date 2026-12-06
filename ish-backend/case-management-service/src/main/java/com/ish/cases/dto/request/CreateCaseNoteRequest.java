package com.ish.cases.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCaseNoteRequest {

    @Size(max = 30)
    @Builder.Default
    private String noteType = "GENERAL";

    @NotBlank
    @Size(max = 4000)
    private String content;
}
