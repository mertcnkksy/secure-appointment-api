package io.github.mertcnkksy.appointment;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private static final Sort BY_START_TIME = Sort.by("startsAt", "id");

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

    @Transactional(readOnly = true)
    public Page<Appointment> searchOwned(String currentUsername, String text, int page, int size) {
        return repository.findByOwnerUsernameAndReasonContainingIgnoreCase(
                currentUsername, text, PageRequest.of(page, size, BY_START_TIME));
    }
}
