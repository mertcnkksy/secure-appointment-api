package io.github.mertcnkksy.appointment;

import java.security.Principal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AppointmentApiTests {

    private static final Principal AYSE = () -> "ayse";
    private static final Principal MEHMET = () -> "mehmet";

    @Autowired
    private MockMvc mvc;

    @Test
    void ownerCanReadOwnAppointment() throws Exception {
        String location = createAsAyse("""
                {"startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                """);

        mvc.perform(get(location).principal(AYSE)).andExpect(status().isOk());
    }

    @Test
    void otherUserGets404() throws Exception {
        String location = createAsAyse("""
                {"startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                """);

        mvc.perform(get(location).principal(MEHMET)).andExpect(status().isNotFound());
    }

    @Test
    void clientCannotChooseOwner() throws Exception {
        String location = createAsAyse("""
                {"ownerUsername": "mehmet", "startsAt": "2030-01-15T09:00:00Z", "reason": "Kontrol"}
                """);

        mvc.perform(get(location).principal(AYSE)).andExpect(status().isOk());
        mvc.perform(get(location).principal(MEHMET)).andExpect(status().isNotFound());
    }

    @Test
    void pastDateIsRejected() throws Exception {
        postAsAyse("""
                {"startsAt": "2020-01-15T09:00:00Z", "reason": "Kontrol"}
                """).andExpect(status().isBadRequest());
    }

    private String createAsAyse(String json) throws Exception {
        return postAsAyse(json)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    private ResultActions postAsAyse(String json) throws Exception {
        return mvc.perform(post("/api/appointments")
                .principal(AYSE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}