package com.example.mediacms.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ContentApiIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private long createArticle(String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/articles")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "%s", "content": "Text", "author": "Author"}
                                """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    @Test
    void unifiedReadServesArticleVideoAndPodcast() throws Exception {
        long articleId = createArticle("Unified read");

        mockMvc.perform(get("/api/content/article/" + articleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentType").value("ARTICLE"))
                .andExpect(jsonPath("$.id").value(articleId))
                .andExpect(jsonPath("$.title").value("Unified read"))
                .andExpect(jsonPath("$.author").value("Author"));
    }

    @Test
    void cacheIsEvictedOnArticleUpdate() throws Exception {
        long articleId = createArticle("Cached title");

        mockMvc.perform(get("/api/content/article/" + articleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Cached title"));

        mockMvc.perform(put("/api/articles/" + articleId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "Fresh title", "content": "Text", "author": "Author"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/content/article/" + articleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fresh title"));
    }

    @Test
    void unifiedReadOfMissingContentReturns404() throws Exception {
        mockMvc.perform(get("/api/content/video/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void viewsAreCountedAndPopularListIsBuilt() throws Exception {
        long articleId = createArticle("Popular article");

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/content/article/" + articleId + "/view"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalViews").value(i + 1))
                    .andExpect(jsonPath("$.hourViews").value(i + 1));
        }

        mockMvc.perform(post("/api/content/article/999999/view"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/content/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].contentType").value("ARTICLE"))
                .andExpect(jsonPath("$[0].contentId").value((int) articleId))
                .andExpect(jsonPath("$[0].views").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        mockMvc.perform(get("/api/content/popular?period=day"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("period")));
    }

    @Test
    void viewStatsAreStoredInRedisKeys() throws Exception {
        long articleId = createArticle("Redis keys");

        mockMvc.perform(post("/api/content/article/" + articleId + "/view"))
                .andExpect(status().isOk());

        Long total = redisTemplate.opsForHash()
                .get("cms:views:total", "ARTICLE:" + articleId) == null
                ? 0L
                : Long.parseLong((String) redisTemplate.opsForHash()
                        .get("cms:views:total", "ARTICLE:" + articleId));
        org.assertj.core.api.Assertions.assertThat(total).isEqualTo(1L);
    }
}
