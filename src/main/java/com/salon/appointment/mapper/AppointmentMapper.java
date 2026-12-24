package com.salon.appointment.mapper;

import com.salon.appointment.dto.request.AppointmentRequest;
import com.salon.appointment.dto.response.AppointmentResponse;
import com.salon.appointment.entity.Appointment;
import org.springframework.stereotype.Component;


@Component

public class AppointmentMapper {

    private AppointmentMapper() {
    }

    public static Appointment toEntity(AppointmentRequest request) {
        Appointment appointment = new Appointment();
        appointment.setCustomerName(request.getCustomerName());
        appointment.setCustomerPhone(request.getCustomerPhone());
        appointment.setServiceName(request.getServiceName());
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        return appointment;
    }

    public static AppointmentResponse toResponse(Appointment appointment) {
        AppointmentResponse response = new AppointmentResponse();
        response.setId(appointment.getId());
        response.setCustomerName(appointment.getCustomerName());
        response.setCustomerPhone(appointment.getCustomerPhone());
        response.setServiceName(appointment.getServiceName());
        response.setAppointmentDate(appointment.getAppointmentDate());
        response.setAppointmentTime(appointment.getAppointmentTime());
        response.setStatus(appointment.getStatus());
        response.setCreatedAt(appointment.getCreatedAt());
        response.setUpdatedAt(appointment.getUpdatedAt());
        return response;
    }
}