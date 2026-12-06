package com.ish.cases.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DecideAppealRequest {

    @Builder.Default
    private boolean overturnedInFavorOfCitizen = false;

    @NotBlank
    @Size(max = 600)
    private String rulingNotes;
}
