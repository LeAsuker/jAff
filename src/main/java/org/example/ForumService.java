package org.example;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ForumService {
    private static final Logger log = LoggerFactory.getLogger(ForumService.class);
    private final EventStore store;
    private final String adminToken;
    public ForumService(EventStore store, @Value("${forum.admin-token:}") String adminToken) { this.store = store; this.adminToken = adminToken; }
    private static String required(String value, String name) {
        if (value == null || value.isBlank()) throw new ForumException(400, name + " is required");
        if (value.length() > 20000) throw new ForumException(400, name + " is too long");
        return value;
    }
    public Forum.ThreadView createThread(String title, String actor) {
        required(title, "title"); required(actor, "actor");
        String id = UUID.randomUUID().toString();
        var event = new Forum.ThreadCreated(title, actor);
        store.append(id, 1, actor, event);
        return Forum.apply(null, id, 1, event);
    }
    public Forum.ThreadView getThread(String id) {
        Forum.ThreadView state = null;
        for (var event : store.forThread(id)) state = Forum.apply(state, id, event.version(), store.decode(event));
        if (state == null) throw new ForumException(404, "Thread not found");
        return state;
    }
    public List<Forum.ThreadView> listThreads() {
        var states = new LinkedHashMap<String, Forum.ThreadView>();
        for (var event : store.all()) states.put(event.threadId(), Forum.apply(states.get(event.threadId()), event.threadId(), event.version(), store.decode(event)));
        return List.copyOf(states.values());
    }
    public Forum.ThreadView addPost(String id, String content, String actor) {
        required(content, "content"); required(actor, "actor");
        var state = getThread(id);
        var event = new Forum.PostAdded(UUID.randomUUID().toString(), content, actor);
        store.append(id, state.version() + 1, actor, event);
        return Forum.apply(state, id, state.version() + 1, event);
    }
    public Forum.ThreadView removePost(String id, String postId, String token) {
        if (adminToken.isBlank() || token == null || !MessageDigest.isEqual(adminToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            log.warn("Admin authorization failed threadId={} postId={}", id, postId);
            throw new ForumException(403, "Admin authorization required");
        }
        var state = getThread(id);
        if (state.posts().stream().noneMatch(p -> p.id().equals(postId))) throw new ForumException(404, "Post not found");
        var event = new Forum.PostRemoved(postId, "admin");
        store.append(id, state.version() + 1, "admin", event);
        return Forum.apply(state, id, state.version() + 1, event);
    }
}
