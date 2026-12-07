package io.github.hammad4477.taskflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TaskFlowApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    /** "Today" is fixed at 8 Dec 2026 so overdue checks are predictable. */
    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-12-08T09:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private String token;
    private long boardId;

    private JsonNode call(MockHttpServletRequestBuilder request, String body, int expectedStatus) throws Exception {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        String response = mvc.perform(request.header("Authorization", token))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return response.isEmpty() ? null : json.readTree(response);
    }

    private String register() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"secret-pass-1\",\"displayName\":\"Hammad\"}".formatted(email)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("accessToken").asText();
    }

    private long addTask(String title) throws Exception {
        return call(post("/api/boards/{id}/tasks", boardId), "{\"title\":\"%s\"}".formatted(title), 201).get("id").asLong();
    }

    private List<String> titlesIn(String status) throws Exception {
        List<String> titles = new ArrayList<>();
        for (JsonNode t : call(get("/api/boards/{id}/tasks", boardId), null, 200)) {
            if (t.get("status").asText().equals(status)) {
                titles.add(t.get("title").asText());
            }
        }
        return titles;
    }

    @BeforeEach
    void setUp() throws Exception {
        token = register();
        boardId = call(post("/api/boards"), "{\"name\":\"Portfolio\"}", 201).get("id").asLong();
    }

    @Test
    void dragAndDropKeepsColumnsInOrder() throws Exception {
        long a = addTask("A");
        addTask("B");
        long c = addTask("C");

        call(patch("/api/tasks/{id}/move", c), "{\"status\":\"TODO\",\"position\":0}", 200);
        assertThat(titlesIn("TODO")).containsExactly("C", "A", "B");

        call(patch("/api/tasks/{id}/move", a), "{\"status\":\"IN_PROGRESS\",\"position\":5}", 200);
        assertThat(titlesIn("TODO")).containsExactly("C", "B");
        assertThat(titlesIn("IN_PROGRESS")).containsExactly("A");

        call(delete("/api/tasks/{id}", c), null, 204);
        JsonNode remaining = call(get("/api/boards/{id}/tasks", boardId), null, 200);
        assertThat(remaining.get(0).get("position").asInt()).isZero();
    }

    @Test
    void statsCountColumnsAndOverdueTasks() throws Exception {
        call(post("/api/boards/{id}/tasks", boardId), "{\"title\":\"Late\",\"dueDate\":\"2026-12-01\"}", 201);
        long done = addTask("Done one");
        call(patch("/api/tasks/{id}/move", done), "{\"status\":\"DONE\",\"position\":0}", 200);

        mvc.perform(get("/api/boards/{id}/stats", boardId).header("Authorization", token))
                .andExpect(jsonPath("$.countByStatus.TODO").value(1))
                .andExpect(jsonPath("$.countByStatus.DONE").value(1))
                .andExpect(jsonPath("$.overdue").value(1))
                .andExpect(jsonPath("$.percentDone").value(50));
    }

    @Test
    void editSearchAndRename() throws Exception {
        long id = addTask("Draft CV");
        call(put("/api/tasks/{id}", id),
                "{\"title\":\"Update CV\",\"description\":\"Add Kafka project\",\"priority\":\"HIGH\"}", 200);
        call(post("/api/boards/{id}/tasks", boardId), "{\"title\":\"Buy groceries\"}", 201);

        mvc.perform(get("/api/boards/{id}/tasks", boardId).param("q", "kafka").header("Authorization", token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].priority").value("HIGH"));

        call(put("/api/boards/{id}", boardId), "{\"name\":\"Job hunt\"}", 200);
        mvc.perform(get("/api/boards").header("Authorization", token))
                .andExpect(jsonPath("$[0].name").value("Job hunt"));
    }

    @Test
    void otherUsersBoardsAreInvisible() throws Exception {
        long taskId = addTask("Private");
        token = register();

        call(get("/api/boards/{id}/tasks", boardId), null, 404);
        call(patch("/api/tasks/{id}/move", taskId), "{\"status\":\"DONE\",\"position\":0}", 404);
        call(delete("/api/boards/{id}", boardId), null, 404);
    }

    @Test
    void deleteBoardRemovesItsTasks() throws Exception {
        addTask("One");
        call(delete("/api/boards/{id}", boardId), null, 204);
        mvc.perform(get("/api/boards").header("Authorization", token)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void authAndValidationErrors() throws Exception {
        mvc.perform(get("/api/boards")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"whatever1\"}"))
                .andExpect(status().isUnauthorized());
        call(post("/api/boards/{id}/tasks", boardId), "{\"title\":\"\"}", 400);
        call(patch("/api/tasks/{id}/move", 999999), "{\"status\":\"DONE\",\"position\":0}", 404);
    }

    @Test
    void loginAfterRegisterAndDuplicateEmail() throws Exception {
        String body = "{\"email\":\"same@example.com\",\"password\":\"secret-pass-1\",\"displayName\":\"Same\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"same@example.com\",\"password\":\"secret-pass-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Same"));
    }
}
