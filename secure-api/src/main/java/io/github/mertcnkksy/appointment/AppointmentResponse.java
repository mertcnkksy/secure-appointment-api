package io.github.mertcnkksy.appointment;

import java.time.Instant;
import java.util.UUID;

public record AppointmentResponse(UUID id, Instant startsAt, String reason) {

    static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(), appointment.getStartsAt(), appointment.getReason());
    }
}