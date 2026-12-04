package org.example;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@AutoConfigureMockMvc
class ForumIntegrationTest {
    static final Path db;
    static { try { db = Files.createTempFile("jaff-test", ".db"); } catch (Exception e) { throw new RuntimeException(e); } }
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + db + "?busy_timeout=5000");
        registry.add("forum.admin-token", () -> "secret");
    }
    @Autowired ForumService forum;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Test void restEndpointsEnforceAdmin() throws Exception {
        var thread = forum.createThread("REST", "agent");
        var post = forum.addPost(thread.id(), "body", "agent").posts().getFirst();
        String path = "/api/threads/" + thread.id() + "/posts/" + post.id();
        mvc.perform(delete(path)).andExpect(status().isForbidden());
        mvc.perform(delete(path).header("X-Admin-Token", "secret")).andExpect(status().isOk()).andExpect(jsonPath("$.posts").isEmpty());
        mvc.perform(get("/api/threads/" + thread.id())).andExpect(status().isOk()).andExpect(jsonPath("$.posts").isEmpty());
    }
    @Test void removalRequiresAdminAndPreservesEvents() {
        var thread = forum.createThread("A title", "alice");
        var withPost = forum.addPost(thread.id(), "hello", "bob");
        var postId = withPost.posts().getFirst().id();
        assertEquals(403, assertThrows(ForumException.class, () -> forum.removePost(thread.id(), postId, "wrong")).status());
        assertEquals(1, forum.getThread(thread.id()).posts().size());
        assertTrue(forum.removePost(thread.id(), postId, "secret").posts().isEmpty());
        assertTrue(forum.getThread(thread.id()).posts().isEmpty());
        assertEquals(3, jdbc.queryForObject("SELECT count(*) FROM events WHERE thread_id = ?", Integer.class, thread.id()));
        assertTrue(jdbc.queryForObject("SELECT payload FROM events WHERE thread_id = ? AND type = 'PostAdded'", String.class, thread.id()).contains("hello"));
        assertEquals(404, assertThrows(ForumException.class, () -> forum.removePost(thread.id(), postId, "secret")).status());
    }
}
