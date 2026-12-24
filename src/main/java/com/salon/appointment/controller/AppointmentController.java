package com.salon.appointment.controller;


import com.salon.appointment.dto.request.AppointmentRequest;
import com.salon.appointment.dto.response.AppointmentResponse;
import com.salon.appointment.entity.Appointment;
import com.salon.appointment.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;


@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor


public class AppointmentController {
    private final AppointmentService appointmentService;

    @PostMapping
    public ResponseEntity<AppointmentResponse> createAppointment(@Valid @RequestBody AppointmentRequest request){
        AppointmentResponse response  = appointmentService.createAppointment(request);

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<Page<AppointmentResponse>> getAllAppointments(

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "3") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(appointmentService.getAllAppointments(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentResponse> getById(@PathVariable UUID id){
        AppointmentResponse appointmentResponse = appointmentService.getAppointmentById(id);
        return ResponseEntity.ok(appointmentResponse);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AppointmentResponse> updateAppointment( @PathVariable  UUID id, @RequestBody @Valid AppointmentRequest request){
        AppointmentResponse updateResponse =  appointmentService.updateAppointment(id,request);
        return ResponseEntity.ok(updateResponse);
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteAppointment(@PathVariable UUID id) {
        appointmentService.deleteAppointment(id);
        return ResponseEntity.ok("Appointment deleted successfully");
    }

}
