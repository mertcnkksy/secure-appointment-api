package io.github.mertcnkksy.appointment;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "appointments")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 100)
    private String ownerUsername;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false, length = 500)
    private String reason;

    protected Appointment() {
    }

    public Appointment(String ownerUsername, Instant startsAt, String reason) {
        this.ownerUsername = ownerUsername;
        this.startsAt = startsAt;
        this.reason = reason;
    }

    public UUID getId() {
        return id;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public String getReason() {
        return reason;
    }
}