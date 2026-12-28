package io.github.mertcnkksy.appointment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class UserApiTests {

    private static final String PASSWORD = "sentetik-parola-1";

    @Autowired
    private MockMvc mvc;

    @Test
    void registeredUserCanAuthenticate() throws Exception {
        register("kayit_testi", PASSWORD).andExpect(status().isCreated());

        mvc.perform(get("/api/appointments/" + UUID.randomUUID())
                        .with(httpBasic("kayit_testi", PASSWORD)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/appointments/" + UUID.randomUUID())
                        .with(httpBasic("kayit_testi", "yanlis-parola-1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateUsernameIsRejected() throws Exception {
        register("cift_kayit", PASSWORD).andExpect(status().isCreated());

        register("cift_kayit", PASSWORD).andExpect(status().isConflict());
    }

    @Test
    void invalidUsernameIsRejected() throws Exception {
        register("Ayse <script>", PASSWORD).andExpect(status().isBadRequest());
    }

    @Test
    void rejectedPasswordIsNotLogged(CapturedOutput output) throws Exception {
        register("gunluk_testi", "gizli-9x7q").andExpect(status().isBadRequest());

        assertThat(output).doesNotContain("gizli-9x7q");
    }

    private ResultActions register(String username, String password) throws Exception {
        return mvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username": "%s", "password": "%s"}
                        """.formatted(username, password)));
    }
}