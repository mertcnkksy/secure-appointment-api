package io.github.mertcnkksy.appointment;

import org.springframework.data.domain.Page;

import java.util.List;

public record AppointmentPage(List<AppointmentResponse> items, int page, int size, long totalItems) {

    static AppointmentPage from(Page<Appointment> result) {
        return new AppointmentPage(
                result.getContent().stream().map(AppointmentResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
