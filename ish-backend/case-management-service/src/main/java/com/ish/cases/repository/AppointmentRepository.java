package com.ish.cases.repository;

import com.ish.cases.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Optional<Appointment> findByAppointmentUuid(String appointmentUuid);

    List<Appointment> findByCaseNumberOrderByScheduledAtAsc(String caseNumber);

    List<Appointment> findByCitizenUsernameOrderByScheduledAtAsc(String citizenUsername);
}
