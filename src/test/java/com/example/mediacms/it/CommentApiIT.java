package com.example.mediacms.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CommentApiIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String createArticle() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/articles")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "Commented article", "content": "Text", "author": "Author"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return String.valueOf(com.jayway.jsonpath.JsonPath
                .read(result.getResponse().getContentAsString(), "$.id"));
    }

    @Test
    void createCommentReplyAndBuildTree() throws Exception {
        String articleId = createArticle();

        MvcResult rootComment = mockMvc.perform(post("/api/content/article/" + articleId + "/comments")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "author": "Alice",
                                  "text": "Great article!",
                                  "metadata": {"source": "web", "rating": 5}
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.metadata.source").value("web"))
                .andExpect(jsonPath("$.replies.length()").value(0))
                .andReturn();
        String rootId = com.jayway.jsonpath.JsonPath
                .read(rootComment.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/content/article/" + articleId + "/comments/" + rootId + "/replies")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"author": "Bob", "text": "Totally agree"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("Bob"));

        MvcResult nestedReply = mockMvc
                .perform(post("/api/content/article/" + articleId + "/comments/" + rootId + "/replies")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"author": "Bob", "text": "Nested reply"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String nestedId = com.jayway.jsonpath.JsonPath
                .read(nestedReply.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/content/article/" + articleId + "/comments/" + nestedId + "/replies")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"author": "Carol", "text": "Reply to reply"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/content/article/" + articleId + "/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].author").value("Alice"))
                .andExpect(jsonPath("$[0].replies", hasSize(2)))
                .andExpect(jsonPath("$[0].replies[0].text").value("Totally agree"));
    }

    @Test
    void createCommentForMissingContentReturns404() throws Exception {
        mockMvc.perform(post("/api/content/article/999999/comments")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"author": "Alice", "text": "Hi"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("999999")));
    }

    @Test
    void commentsWithUnknownContentTypeReturn400() throws Exception {
        mockMvc.perform(get("/api/content/book/1/comments"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("Unknown content type")));
    }

    @Test
    void commentsWithInvalidContentIdReturn400() throws Exception {
        mockMvc.perform(post("/api/content/article/not-a-number/comments")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"author": "Alice", "text": "Hi"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("not-a-number")));
    }

    @Test
    void commentWithBlankAuthorReturns400() throws Exception {
        String articleId = createArticle();

        mockMvc.perform(post("/api/content/article/" + articleId + "/comments")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"author": "", "text": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.field == 'author')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field == 'text')]").exists());
    }

    @Test
    void replyForMissingCommentReturns404() throws Exception {
        String articleId = createArticle();

        mockMvc.perform(post("/api/content/article/" + articleId + "/comments/ghost-id/replies")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"author": "Alice", "text": "Hi"}
                                """))
                .andExpect(status().isNotFound());
    }
}
