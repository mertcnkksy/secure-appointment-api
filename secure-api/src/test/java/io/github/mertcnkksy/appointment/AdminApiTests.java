package io.github.mertcnkksy.appointment;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfig.class)
class AdminApiTests {

    private static final String ADMIN_USERS = "/api/admin/users";
    private static final String PASSWORD = "sentetik-parola-1";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService userService;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PostgreSQLContainer postgres;

    @Test
    void anonymousCannotListUsers() throws Exception {
        mvc.perform(get(ADMIN_USERS)).andExpect(status().isUnauthorized());
    }

    @Test
    void normalUserCannotListUsers() throws Exception {
        userService.register("normal_testi", PASSWORD);

        listUsersWith(tokenFor("normal_testi")).andExpect(status().isForbidden());
    }

    @Test
    void adminCanListUsersWithoutPasswordHashes() throws Exception {
        userService.register("yonetici_testi", PASSWORD);
        promoteToAdmin("yonetici_testi");

        listUsersWith(tokenFor("yonetici_testi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].username").exists())
                .andExpect(jsonPath("$.items[0].passwordHash").doesNotExist());
    }

    @Test
    void roleSentDuringRegistrationIsIgnored() throws Exception {
        mvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "rol_testi", "password": "%s", "role": "ADMIN"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isCreated());

        assertThat(users.findByUsername("rol_testi").orElseThrow().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void applicationCannotCreateAdmin() {
        assertThatThrownBy(() -> jdbc.update("""
                insert into users (id, username, password_hash, role)
                values (gen_random_uuid(), 'sahte_yonetici', 'x', 'ADMIN')
                """))
                .rootCause()
                .hasMessageContaining("permission denied");
    }

    @Test
    void applicationCannotPromoteUser() {
        assertThatThrownBy(() -> jdbc.update("update users set role = 'ADMIN'"))
                .rootCause()
                .hasMessageContaining("permission denied");
    }

    @Test
    void pageSizeIsLimited() throws Exception {
        mvc.perform(get(ADMIN_USERS).param("size", "101").with(user("yonetici").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    private ResultActions listUsersWith(String token) throws Exception {
        return mvc.perform(get(ADMIN_USERS).header("Authorization", "Bearer " + token));
    }

    private String tokenFor(String username) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "%s", "password": "%s"}
                                """.formatted(username, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private void promoteToAdmin(String username) throws SQLException {
        try (Connection owner = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             PreparedStatement update = owner.prepareStatement(
                     "update users set role = 'ADMIN' where username = ?")) {
            update.setString(1, username);
            assertThat(update.executeUpdate()).isEqualTo(1);
        }
    }
}
