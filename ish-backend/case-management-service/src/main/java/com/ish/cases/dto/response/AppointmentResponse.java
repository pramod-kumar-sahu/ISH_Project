package com.ish.cases.dto.response;

import com.ish.cases.entity.AppointmentChannel;
import com.ish.cases.entity.AppointmentStatus;
import com.ish.cases.entity.AppointmentType;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointmentResponse {

    private String appointmentUuid;
    private String caseNumber;
    private String citizenUsername;
    private String caseworkerUsername;
    private AppointmentType appointmentType;
    private AppointmentChannel channel;
    private Instant scheduledAt;
    private AppointmentStatus status;
    private String meetingNotes;
    private Instant createdAt;
}
