package com.example.mediacms.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VideoApiIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String VIDEO_JSON = """
            {
              "title": "Platform overview",
              "url": "https://cdn.example.com/videos/overview.mp4",
              "durationSeconds": 310
            }
            """;

    @Test
    void createGetUpdateDeleteVideo() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/videos")
                        .contentType(APPLICATION_JSON)
                        .content(VIDEO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.durationSeconds").value(310))
                .andReturn();

        Long id = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/videos/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://cdn.example.com/videos/overview.mp4"));

        mockMvc.perform(put("/api/videos/" + id)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Platform overview v2",
                                  "url": "https://cdn.example.com/videos/overview-v2.mp4",
                                  "durationSeconds": 320
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Platform overview v2"));

        mockMvc.perform(delete("/api/videos/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/videos/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void createWithInvalidUrlAndNonPositiveDurationReturns400() throws Exception {
        mockMvc.perform(post("/api/videos")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Broken video",
                                  "url": "not-a-url",
                                  "durationSeconds": -5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.violations[?(@.field == 'url')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field == 'durationSeconds')]").exists());
    }

    @Test
    void getMissingVideoReturns404() throws Exception {
        mockMvc.perform(get("/api/videos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("999999")));
    }
}
