package io.github.mertcnkksy.appointment;

import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfig.class)
class AppointmentApiTests {

    private static final RequestPostProcessor AYSE = user("ayse");
    private static final RequestPostProcessor MEHMET = user("mehmet");

    @Autowired
    private MockMvc mvc;

    @Test
    void ownerCanReadOwnAppointment() throws Exception {
        String location = createAsAyse("""
                {"startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                """);

        mvc.perform(get(location).with(AYSE)).andExpect(status().isOk());
    }

    @Test
    void otherUserGets404() throws Exception {
        String location = createAsAyse("""
                {"startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                """);

        mvc.perform(get(location).with(MEHMET)).andExpect(status().isNotFound());
    }

    @Test
    void clientCannotChooseOwner() throws Exception {
        String location = createAsAyse("""
                {"ownerUsername": "mehmet", "startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                """);

        mvc.perform(get(location).with(AYSE)).andExpect(status().isOk());
        mvc.perform(get(location).with(MEHMET)).andExpect(status().isNotFound());
    }

    @Test
    void pastDateIsRejected() throws Exception {
        postAsAyse("""
                {"startsAt": "2020-01-15T09:00:00Z", "reason": "Kontrol"}
                """).andExpect(status().isBadRequest());
    }

    @Test
    void anonymousCannotRead() throws Exception {
        mvc.perform(get("/api/appointments/" + UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousCannotCreate() throws Exception {
        mvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private String createAsAyse(String json) throws Exception {
        return postAsAyse(json)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    private ResultActions postAsAyse(String json) throws Exception {
        return mvc.perform(post("/api/appointments")
                .with(AYSE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}