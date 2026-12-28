package io.github.mertcnkksy.appointment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestDatabaseConfig.class)
class DatabaseRoleTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void applicationUsesLimitedRole() {
        String role = jdbc.queryForObject("select current_user", String.class);

        assertThat(role).isEqualTo("appointments_app");
    }

    @Test
    void applicationCannotDeleteAppointments() {
        assertThatThrownBy(() -> jdbc.update("delete from appointments"))
                .rootCause()
                .hasMessageContaining("permission denied");
    }
}