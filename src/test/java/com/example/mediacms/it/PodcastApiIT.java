package com.example.mediacms.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PodcastApiIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createPodcastManageEpisodesAndDeleteWithCascade() throws Exception {
        MvcResult createdPodcast = mockMvc.perform(post("/api/podcasts")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "DevTalk"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long podcastId = com.jayway.jsonpath.JsonPath
                .read(createdPodcast.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/podcasts/" + podcastId + "/episodes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "episodeNumber": 1,
                                  "title": "Pilot",
                                  "audioUrl": "https://cdn.example.com/pilot.mp3",
                                  "durationSeconds": 1200
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.episodeNumber").value(1));

        mockMvc.perform(post("/api/podcasts/" + podcastId + "/episodes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "episodeNumber": 2,
                                  "title": "Second",
                                  "audioUrl": "https://cdn.example.com/second.mp3",
                                  "durationSeconds": 900
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/podcasts/" + podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.episodes.length()").value(2))
                .andExpect(jsonPath("$.episodes[0].episodeNumber").value(1))
                .andExpect(jsonPath("$.episodes[1].episodeNumber").value(2));

        mockMvc.perform(put("/api/podcasts/" + podcastId + "/episodes/1")
                        .contentType(APPLICATION_JSON).content("""
                                {
                                  "episodeNumber": 1,
                                  "title": "Pilot (remastered)",
                                  "audioUrl": "https://cdn.example.com/pilot-v2.mp3",
                                  "durationSeconds": 1300
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Pilot (remastered)"));

        mockMvc.perform(delete("/api/podcasts/" + podcastId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/podcasts/" + podcastId))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEpisodeNumberReturns409() throws Exception {
        MvcResult createdPodcast = mockMvc.perform(post("/api/podcasts")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "Conflicts"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long podcastId = com.jayway.jsonpath.JsonPath
                .read(createdPodcast.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/podcasts/" + podcastId + "/episodes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "episodeNumber": 1,
                                  "title": "First",
                                  "audioUrl": "https://cdn.example.com/first.mp3",
                                  "durationSeconds": 60
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/podcasts/" + podcastId + "/episodes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "episodeNumber": 1,
                                  "title": "Duplicate",
                                  "audioUrl": "https://cdn.example.com/dup.mp3",
                                  "durationSeconds": 60
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("already exists")));
    }

    @Test
    void episodeForMissingPodcastReturns404() throws Exception {
        mockMvc.perform(post("/api/podcasts/999999/episodes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "episodeNumber": 1,
                                  "title": "Orphan",
                                  "audioUrl": "https://cdn.example.com/orphan.mp3",
                                  "durationSeconds": 60
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidEpisodeReturns400() throws Exception {
        MvcResult createdPodcast = mockMvc.perform(post("/api/podcasts")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "Validation"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long podcastId = com.jayway.jsonpath.JsonPath
                .read(createdPodcast.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/podcasts/" + podcastId + "/episodes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "episodeNumber": -1,
                                  "title": "",
                                  "audioUrl": "not-a-url",
                                  "durationSeconds": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.field == 'episodeNumber')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field == 'title')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field == 'audioUrl')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field == 'durationSeconds')]").exists());
    }

    @Test
    void deleteEpisodeReturns204AndRemovesEpisode() throws Exception {
        MvcResult createdPodcast = mockMvc.perform(post("/api/podcasts")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "Episodes"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long podcastId = com.jayway.jsonpath.JsonPath
                .read(createdPodcast.getResponse().getContentAsString(), "$.id");

        MvcResult createdEpisode = mockMvc.perform(post("/api/podcasts/" + podcastId + "/episodes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "episodeNumber": 1,
                                  "title": "Solo",
                                  "audioUrl": "https://cdn.example.com/solo.mp3",
                                  "durationSeconds": 60
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long episodeId = com.jayway.jsonpath.JsonPath
                .read(createdEpisode.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(delete("/api/podcasts/" + podcastId + "/episodes/" + episodeId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/podcasts/" + podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.episodes.length()").value(0));
    }
}
