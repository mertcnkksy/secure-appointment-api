package io.github.mertcnkksy.appointment;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({AppointmentService.class, TestDatabaseConfig.class})
class AppointmentServiceTests {

    private static final CreateAppointmentRequest REQUEST =
            new CreateAppointmentRequest(Instant.parse("2030-01-15T09:00:00Z"), "Kontrol");

    @Autowired
    private AppointmentService service;

    @Test
    void ownerIsTheCurrentUser() {
        Appointment created = service.create(REQUEST, "ayse");

        assertThat(created.getId()).isNotNull();
        assertThat(created.getOwnerUsername()).isEqualTo("ayse");
    }

    @Test
    void otherUserGetsNotFound() {
        Appointment created = service.create(REQUEST, "ayse");

        assertThatThrownBy(() -> service.getOwned(created.getId(), "mehmet"))
                .isInstanceOf(AppointmentNotFoundException.class);
    }
}