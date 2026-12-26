package com.salon.appointment.repository;

import com.salon.appointment.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;


@Repository
public interface AppointmentRepository  extends JpaRepository<Appointment, UUID> {

    boolean existsByCustomerPhoneAndAppointmentDateAndAppointmentTime(
            String customerPhone,
            LocalDate appointmentDate,
            LocalTime appointmentTime
    );
}
