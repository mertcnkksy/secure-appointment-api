package io.github.mertcnkksy.appointment;

import org.springframework.context.annotation.Import;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestDatabaseConfig.class)
class AppointmentRepositoryTests {

    private static final Instant STARTS_AT = Instant.parse("2030-01-15T09:00:00Z");

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private AppointmentRepository repository;

    @Test
    void ownerCanFindOwnAppointment() {
        Appointment saved = entityManager.persistAndFlush(
                new Appointment("ayse", STARTS_AT, "Kontrol"));
        entityManager.clear();

        var found = repository.findByIdAndOwnerUsername(saved.getId(), "ayse");

        assertThat(found).isPresent();
        assertThat(found.get().getReason()).isEqualTo("Kontrol");
    }

    @Test
    void otherUserCannotFindAppointment() {
        Appointment saved = entityManager.persistAndFlush(
                new Appointment("ayse", STARTS_AT, "Kontrol"));
        entityManager.clear();

        var found = repository.findByIdAndOwnerUsername(saved.getId(), "mehmet" );

        assertThat(found).isEmpty();
    }
}