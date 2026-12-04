package org.example;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class EventStore {
    private static final Logger log = LoggerFactory.getLogger(EventStore.class);
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    public record StoredEvent(String threadId, long version, String type, String payload) {}
    public EventStore(JdbcTemplate jdbc, ObjectMapper json) { this.jdbc = jdbc; this.json = json; }
    @PostConstruct void initialize() {
        jdbc.execute("PRAGMA journal_mode=WAL");
        jdbc.execute("CREATE TABLE IF NOT EXISTS events (sequence INTEGER PRIMARY KEY AUTOINCREMENT, thread_id TEXT NOT NULL, version INTEGER NOT NULL, type TEXT NOT NULL, occurred_at TEXT NOT NULL, actor TEXT NOT NULL, payload TEXT NOT NULL, UNIQUE(thread_id, version))");
        log.info("Event store initialized");
    }
    public List<StoredEvent> all() {
        return jdbc.query("SELECT thread_id, version, type, payload FROM events ORDER BY sequence", (rs, row) -> new StoredEvent(rs.getString(1), rs.getLong(2), rs.getString(3), rs.getString(4)));
    }
    public List<StoredEvent> forThread(String id) {
        return jdbc.query("SELECT thread_id, version, type, payload FROM events WHERE thread_id = ? ORDER BY version", (rs, row) -> new StoredEvent(rs.getString(1), rs.getLong(2), rs.getString(3), rs.getString(4)), id);
    }
    public void append(String id, long version, String actor, Forum.Event event) {
        try {
            jdbc.update("INSERT INTO events(thread_id, version, type, occurred_at, actor, payload) VALUES (?, ?, ?, ?, ?, ?)", id, version, event.getClass().getSimpleName(), Instant.now().toString(), actor, json.writeValueAsString(event));
            log.info("Event appended threadId={} version={} type={} actor={}", id, version, event.getClass().getSimpleName(), actor);
        } catch (DuplicateKeyException e) {
            log.warn("Concurrent append rejected threadId={} version={}", id, version);
            throw new ForumException(409, "Concurrent modification; retry the request");
        } catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize event", e); }
    }
    public Forum.Event decode(StoredEvent e) {
        try {
            return switch (e.type()) {
                case "ThreadCreated" -> json.readValue(e.payload(), Forum.ThreadCreated.class);
                case "PostAdded" -> json.readValue(e.payload(), Forum.PostAdded.class);
                case "PostRemoved" -> json.readValue(e.payload(), Forum.PostRemoved.class);
                default -> throw new IllegalStateException("Unknown event type: " + e.type());
            };
        } catch (JsonProcessingException ex) { throw new IllegalStateException("Cannot deserialize event", ex); }
    }
}
