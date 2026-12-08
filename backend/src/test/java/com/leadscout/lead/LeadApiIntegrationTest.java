package com.leadscout.lead;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end API test in demo mode (no API keys) against an in-memory database. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL",
        "app.places.api-key=",
        "app.gemini.api-key="
})
@AutoConfigureMockMvc
class LeadApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    LeadRepository repo;

    @Test
    void searchScoreDraftAndExport() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(jsonPath("$.placesMode").value("demo"))
                .andExpect(jsonPath("$.aiEnabled").value(false));

        String body = """
                {"businessType":"dental clinics","city":"Hyderabad","offering":"website design"}""";
        mvc.perform(post("/api/searches").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(5))))
                .andExpect(jsonPath("$[0].score").isNumber())
                .andExpect(jsonPath("$[0].scoreReason").isNotEmpty());

        // Searching again must not create duplicates
        long count = repo.count();
        mvc.perform(post("/api/searches").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        org.assertj.core.api.Assertions.assertThat(repo.count()).isEqualTo(count);

        Long id = repo.findAllByOrderByScoreDescIdDesc().get(0).getId();

        mvc.perform(post("/api/leads/" + id + "/outreach").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senderName\":\"Ravi\"}"))
                .andExpect(jsonPath("$.outreachMessage", containsString("Ravi")));

        mvc.perform(patch("/api/leads/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONTACTED\"}"))
                .andExpect(jsonPath("$.status").value("CONTACTED"));

        mvc.perform(get("/api/leads").param("status", "CONTACTED"))
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(get("/api/leads/export.csv"))
                .andExpect(status().isOk())
                .andExpect(content().string(startsWith("Name,Score,Status")));
    }

    @Test
    void rejectsEmptySearch() throws Exception {
        mvc.perform(post("/api/searches").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessType\":\"\",\"city\":\"Pune\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
