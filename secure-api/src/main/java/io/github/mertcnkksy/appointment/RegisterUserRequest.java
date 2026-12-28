package io.github.mertcnkksy.appointment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterUserRequest(
        @NotNull @Pattern(regexp = "[a-z0-9_]{3,30}") String username,
        @NotNull @Size(min = 12, max = 128) String password) {

    @Override
    public String toString() {
        return "RegisterUserRequest[username=" + username + "]";
    }
}