package com.salon.appointment.service;


import org.springframework.data.domain.Page;
import com.salon.appointment.dto.request.AppointmentRequest;
import com.salon.appointment.dto.response.AppointmentResponse;
import org.springframework.data.domain.Pageable;


import java.util.List;
import java.util.UUID;

public interface AppointmentService {

    AppointmentResponse createAppointment(AppointmentRequest request);

    Page<AppointmentResponse> getAllAppointments(Pageable pageable);

    AppointmentResponse getAppointmentById(UUID id);

    AppointmentResponse updateAppointment(UUID id, AppointmentRequest request);

    void deleteAppointment(UUID id);
}