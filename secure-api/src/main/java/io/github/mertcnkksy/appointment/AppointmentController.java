package io.github.mertcnkksy.appointment;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> create(
            @Valid @RequestBody CreateAppointmentRequest request, Principal principal) {
        Appointment created = service.create(request, principal.getName());
        return ResponseEntity
                .created(URI.create("/api/appointments/" + created.getId()))
                .body(AppointmentResponse.from(created));
    }

    @GetMapping("/{id}")
    public AppointmentResponse get(@PathVariable UUID id, Principal principal) {
        return AppointmentResponse.from(service.getOwned(id, principal.getName()));
    }
}