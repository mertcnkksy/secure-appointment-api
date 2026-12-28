package io.github.mertcnkksy.appointment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfig.class)
class AppointmentSearchApiTests {

    private static final Instant FIRST_DAY = Instant.parse("2030-01-15T09:00:00Z");
    private static final Instant SECOND_DAY = Instant.parse("2030-01-16T09:00:00Z");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppointmentService service;

    @Test
    void listContainsOnlyOwnAppointments() throws Exception {
        create("liste_ayse", FIRST_DAY, "Kontrol");
        create("liste_mehmet", FIRST_DAY, "Kontrol");

        search("liste_ayse", "", "0", "20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void searchIgnoresCase() throws Exception {
        create("arama_testi", FIRST_DAY, "Kontrol muayenesi");
        create("arama_testi", SECOND_DAY, "Tahlil");

        search("arama_testi", "KONTROL", "0", "20")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].reason").value("Kontrol muayenesi"));
    }

    @Test
    void resultsAreSplitIntoPages() throws Exception {
        create("sayfa_testi", SECOND_DAY, "Ikinci");
        create("sayfa_testi", FIRST_DAY, "Birinci");

        search("sayfa_testi", "", "0", "1")
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].reason").value("Birinci"))
                .andExpect(jsonPath("$.totalItems").value(2));
    }

    @ParameterizedTest
    @CsvSource({"0, 101", "0, 0", "-1, 20"})
    void invalidPagingIsRejected(String page, String size) throws Exception {
        search("sinir_testi", "", page, size).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"' or 1=1 --", "') or 1=1 --", "%", "_"})
    void searchTextIsTreatedAsData(String text) throws Exception {
        create("enjeksiyon_testi", FIRST_DAY, "Kontrol");

        search("enjeksiyon_testi", text, "0", "20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void anonymousCannotList() throws Exception {
        mvc.perform(get("/api/appointments")).andExpect(status().isUnauthorized());
    }

    private void create(String owner, Instant startsAt, String reason) {
        service.create(new CreateAppointmentRequest(startsAt, reason), owner);
    }

    private ResultActions search(String username, String text, String page, String size)
            throws Exception {
        return mvc.perform(get("/api/appointments")
                .param("q", text)
                .param("page", page)
                .param("size", size)
                .with(user(username)));
    }
}
