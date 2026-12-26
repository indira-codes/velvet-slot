package com.salon.appointment.service.impl;


import com.salon.appointment.dto.request.AppointmentRequest;
import com.salon.appointment.dto.response.AppointmentResponse;
import com.salon.appointment.entity.Appointment;
import com.salon.appointment.entity.AppointmentStatus;
import com.salon.appointment.exception.ResourceNotFoundException;
import com.salon.appointment.mapper.AppointmentMapper;
import com.salon.appointment.repository.AppointmentRepository;
import com.salon.appointment.service.AppointmentService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;


@RequiredArgsConstructor
@Service
public class AppointmentServiceImpl implements AppointmentService {


    private final AppointmentRepository appointmentRepository;
    private final AppointmentMapper appointmentMapper;


    @Override
    @Transactional
    public AppointmentResponse createAppointment(AppointmentRequest request) {


        boolean exists = appointmentRepository
                .existsByCustomerPhoneAndAppointmentDateAndAppointmentTime(
                        request.getCustomerPhone(),
                        request.getAppointmentDate(),
                        request.getAppointmentTime()
                );
        if(exists){
            throw new RuntimeException("Appointment already exists for this phone, date and time");
        }

        Appointment appointment = AppointmentMapper.toEntity(request);
        appointment.setStatus(AppointmentStatus.PENDING);
        appointment.setCreatedAt(LocalDateTime.now());
        appointment.setUpdatedAt(LocalDateTime.now());


      Appointment  saved  = appointmentRepository.save(appointment);

        return appointmentMapper.toResponse(saved);
    }

    @Override

    public Page<AppointmentResponse> getAllAppointments(Pageable pageable) {
        return appointmentRepository.findAll(pageable)
                .map(AppointmentMapper::toResponse);
    }

    @Override
    public AppointmentResponse getAppointmentById(UUID id) {

        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("appointment with this id not found" + id));
        return AppointmentMapper.toResponse(appointment);
    }

    @Override
    @Transactional
    public AppointmentResponse updateAppointment(UUID id, AppointmentRequest request) {
       Appointment appointment =  appointmentRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("This Appointment not found with this id" +id));

       appointment.setCustomerName(request.getCustomerName());
       appointment.setCustomerPhone(request.getCustomerPhone());
       appointment.setServiceName(request.getServiceName());
       appointment.setAppointmentDate(request.getAppointmentDate());
       appointment.setAppointmentTime(request.getAppointmentTime());

       Appointment updatedAppointment =   appointmentRepository.save(appointment);
       return AppointmentMapper.toResponse(updatedAppointment);
    }

    @Override
    @Transactional
    public void deleteAppointment(UUID id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(()->  new ResourceNotFoundException("This Id " + id + " does not exist"));
        appointmentRepository.delete(appointment);




    }
}
