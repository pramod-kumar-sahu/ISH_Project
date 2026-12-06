package com.ish.document.dto.request;

import com.ish.document.entity.DocumentVerificationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewDocumentRequest {

    @NotNull
    private DocumentVerificationStatus status;

    @NotBlank
    @Size(max = 500)
    private String reviewNotes;
}
