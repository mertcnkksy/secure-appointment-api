package io.github.mertcnkksy.appointment;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    Optional<Appointment> findByIdAndOwnerUsername(UUID id, String ownerUsername);

    Page<Appointment> findByOwnerUsernameAndReasonContainingIgnoreCase(
            String ownerUsername, String text, Pageable pageable);
}
