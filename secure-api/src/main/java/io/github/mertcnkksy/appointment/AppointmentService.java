package io.github.mertcnkksy.appointment;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private final AppointmentRepository repository;

    public AppointmentService(AppointmentRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Appointment create(CreateAppointmentRequest request, String currentUsername) {
        return repository.save(
                new Appointment(currentUsername, request.startsAt(), request.reason()));
    }

    @Transactional(readOnly = true)
    public Appointment getOwned(UUID id, String currentUsername) {
        return repository.findByIdAndOwnerUsername(id, currentUsername)
                .orElseThrow(AppointmentNotFoundException::new);
    }
}