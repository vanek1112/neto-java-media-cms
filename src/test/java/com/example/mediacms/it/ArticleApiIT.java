package com.example.mediacms.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ArticleApiIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String ARTICLE_JSON = """
            {
              "title": "Integration test article",
              "content": "Some meaningful text",
              "author": "Jane Doe",
              "publishedAt": "2026-01-15T10:00:00Z"
            }
            """;

    private long createArticle(String json) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/articles")
                        .contentType(APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        Long id = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id;
    }

    @Test
    void createGetUpdateDeleteArticle() throws Exception {
        long id = createArticle(ARTICLE_JSON);

        mockMvc.perform(get("/api/articles/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Integration test article"))
                .andExpect(jsonPath("$.author").value("Jane Doe"));

        mockMvc.perform(put("/api/articles/" + id)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated title",
                                  "content": "Updated text",
                                  "author": "John Doe",
                                  "publishedAt": "2026-02-01T09:00:00Z"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.author").value("John Doe"));

        mockMvc.perform(delete("/api/articles/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/articles/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void findAllReturnsArticles() throws Exception {
        createArticle(ARTICLE_JSON);

        mockMvc.perform(get("/api/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void getMissingArticleReturns404WithUniformError() throws Exception {
        mockMvc.perform(get("/api/articles/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/articles/999999"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void createWithBlankTitleReturns400AndViolations() throws Exception {
        mockMvc.perform(post("/api/articles")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "", "content": " ", "author": "Jane"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.violations[?(@.field == 'title')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field == 'content')]").exists());
    }

    @Test
    void createWithMalformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/articles")
                        .contentType(APPLICATION_JSON)
                        .content("{ not valid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deleteMissingArticleReturns404() throws Exception {
        mockMvc.perform(delete("/api/articles/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("999999")));
    }

    @Test
    void createdLocationHeaderPointsToNewArticle() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/articles")
                        .contentType(APPLICATION_JSON)
                        .content(ARTICLE_JSON))
                .andExpect(status().isCreated())
                .andReturn();
        String location = result.getResponse().getHeader("Location");
        assertThat(location).startsWith("/api/articles/");
    }
}
