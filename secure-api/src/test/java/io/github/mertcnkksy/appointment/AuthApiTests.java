package io.github.mertcnkksy.appointment;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfig.class)
class AuthApiTests {

    private static final String PASSWORD = "sentetik-parola-1";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService userService;

    @Test
    void tokenGivesAccessOnlyToOwnAppointments() throws Exception {
        userService.register("token_ayse", PASSWORD);
        userService.register("token_mehmet", PASSWORD);
        String ayse = "Bearer " + tokenFor("token_ayse");
        String mehmet = "Bearer " + tokenFor("token_mehmet");

        String location = mvc.perform(post("/api/appointments")
                        .header("Authorization", ayse)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location).header("Authorization", ayse)).andExpect(status().isOk());
        mvc.perform(get(location).header("Authorization", mehmet)).andExpect(status().isNotFound());
    }

    @Test
    void wrongPasswordAndUnknownUserLookTheSame() throws Exception {
        userService.register("giris_testi", PASSWORD);

        login("giris_testi", "yanlis-parola-1")
                .andExpect(status().isUnauthorized()).andExpect(content().string(""));
        login("olmayan_kisi", PASSWORD)
                .andExpect(status().isUnauthorized()).andExpect(content().string(""));
    }

    @Test
    void basicAuthenticationIsNoLongerAccepted() throws Exception {
        userService.register("basic_testi", PASSWORD);

        mvc.perform(get("/api/appointments/" + UUID.randomUUID())
                        .with(httpBasic("basic_testi", PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        mvc.perform(get("/api/appointments/" + UUID.randomUUID())
                        .header("Authorization", "Bearer gecersiz.token.degeri"))
                .andExpect(status().isUnauthorized());
    }

    private String tokenFor(String username) throws Exception {
        String body = login(username, PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username": "%s", "password": "%s"}
                        """.formatted(username, password)));
    }
}
