package io.github.mertcnkksy.appointment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.limits.registration-per-ip=2")
@AutoConfigureMockMvc
@Import(TestDatabaseConfig.class)
class RateLimitApiTests {

    private static final String PASSWORD = "sentetik-parola-1";
    private static final String WRONG_PASSWORD = "yanlis-parola-1";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService userService;

    @Test
    void loginIsBlockedAfterFiveFailures() throws Exception {
        userService.register("sinir_ayse", PASSWORD);
        userService.register("sinir_mehmet", PASSWORD);
        failLogin("sinir_ayse", "10.0.0.1", 5);

        login("sinir_ayse", PASSWORD, "10.0.0.1")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "300"));
        login("sinir_mehmet", PASSWORD, "10.0.0.1").andExpect(status().isOk());
    }

    @Test
    void successfulLoginClearsFailures() throws Exception {
        userService.register("sifirlama_testi", PASSWORD);
        failLogin("sifirlama_testi", "10.0.0.2", 4);
        login("sifirlama_testi", PASSWORD, "10.0.0.2").andExpect(status().isOk());

        failLogin("sifirlama_testi", "10.0.0.2", 5);
    }

    @Test
    void forwardedHeaderCannotBypassTheLimit() throws Exception {
        failLogin("olmayan_kisi", "10.0.0.3", 5);

        mvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", "203.0.113.7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("olmayan_kisi", WRONG_PASSWORD))
                        .with(from("10.0.0.3")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void registrationIsLimitedPerAddress() throws Exception {
        register("kayit_sinir_1", "10.0.0.4").andExpect(status().isCreated());
        register("kayit_sinir_2", "10.0.0.4").andExpect(status().isCreated());

        register("kayit_sinir_3", "10.0.0.4").andExpect(status().isTooManyRequests());
        register("kayit_sinir_3", "10.0.0.5").andExpect(status().isCreated());
    }

    private void failLogin(String username, String ip, int times) throws Exception {
        for (int attempt = 0; attempt < times; attempt++) {
            login(username, WRONG_PASSWORD, ip).andExpect(status().isUnauthorized());
        }
    }

    private ResultActions login(String username, String password, String ip) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentials(username, password))
                .with(from(ip)));
    }

    private ResultActions register(String username, String ip) throws Exception {
        return mvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentials(username, PASSWORD))
                .with(from(ip)));
    }

    private static String credentials(String username, String password) {
        return """
                {"username": "%s", "password": "%s"}
                """.formatted(username, password);
    }

    private static RequestPostProcessor from(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }
}
