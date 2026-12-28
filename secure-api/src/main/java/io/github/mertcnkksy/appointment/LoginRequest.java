package io.github.mertcnkksy.appointment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotNull @Size(max = 30) String username,
        @NotNull @Size(max = 128) String password) {

    @Override
    public String toString() {
        return "LoginRequest[username=" + username + "]";
    }
}
