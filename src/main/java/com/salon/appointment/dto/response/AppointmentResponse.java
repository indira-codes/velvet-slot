package com.salon.appointment.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.salon.appointment.entity.AppointmentStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter



@JsonPropertyOrder({
        "id",
        "customerName",
        "customerPhone",
        "serviceName",
        "appointmentDate",
        "appointmentTime",
        "status",
        "createdAt",
        "updatedAt"
})
public class AppointmentResponse {

    private UUID id;
    private String customerName;
    private String customerPhone;
    private String serviceName;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private AppointmentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}