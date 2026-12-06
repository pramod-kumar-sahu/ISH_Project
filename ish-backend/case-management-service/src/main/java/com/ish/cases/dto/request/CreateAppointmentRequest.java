package com.ish.cases.dto.request;

import com.ish.cases.entity.AppointmentChannel;
import com.ish.cases.entity.AppointmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAppointmentRequest {

    @NotBlank
    @Size(max = 32)
    private String caseNumber;

    @NotNull
    private AppointmentType appointmentType;

    @Builder.Default
    private AppointmentChannel channel = AppointmentChannel.PHONE;

    @NotNull
    private Instant scheduledAt;

    @Size(max = 500)
    private String meetingNotes;
}
