package com.seatlock.event;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class EventApiTest {

    private static final String VALID = """
            {"name":"Jazz Night","venue":"Blue Hall","startsAt":"2099-01-01T19:00:00Z","currency":"USD",
             "sections":[{"name":"A","seatCount":2,"priceCents":5000},{"name":"B","seatCount":1,"priceCents":3000}]}""";

    @Autowired
    MockMvc mvc;

    private ResultActions create(String json) throws Exception {
        return mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void createsAnEventWithItsSeats() throws Exception {
        String location = create(VALID).andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Jazz Night"));
        mvc.perform(get(location + "/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].label").value("A-1"))
                .andExpect(jsonPath("$[2].priceCents").value(3000));
        mvc.perform(get("/api/events?size=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void explainsWhichFieldsAreInvalid() throws Exception {
        create(VALID.replace("Jazz Night", "").replace("2099", "2001").replace("5000", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors", hasItem(containsString("startsAt"))));
    }

    @Test
    void rejectsDuplicateSections() throws Exception {
        create(VALID.replace("\"B\"", "\"A\"")).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsOversizedPages() throws Exception {
        mvc.perform(get("/api/events?size=5000")).andExpect(status().isBadRequest());
    }

    @Test
    void returns404ForAnUnknownEvent() throws Exception {
        mvc.perform(get("/api/events/" + UUID.randomUUID())).andExpect(status().isNotFound());
        mvc.perform(get("/api/events/" + UUID.randomUUID() + "/seats")).andExpect(status().isNotFound());
    }
}
