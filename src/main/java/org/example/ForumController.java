package org.example;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/threads")
public class ForumController {
    private final ForumService forum;
    public record CreateThread(String title, String actor) {}
    public record AddPost(String content, String actor) {}
    public ForumController(ForumService forum) { this.forum = forum; }
    @GetMapping public List<Forum.ThreadView> list() { return forum.listThreads(); }
    @GetMapping("/{id}") public Forum.ThreadView get(@PathVariable String id) { return forum.getThread(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Forum.ThreadView create(@RequestBody CreateThread request) { return forum.createThread(request.title(), request.actor()); }
    @PostMapping("/{id}/posts") @ResponseStatus(HttpStatus.CREATED) public Forum.ThreadView add(@PathVariable String id, @RequestBody AddPost request) { return forum.addPost(id, request.content(), request.actor()); }
    @DeleteMapping("/{id}/posts/{postId}") public Forum.ThreadView remove(@PathVariable String id, @PathVariable String postId, @RequestHeader(value="X-Admin-Token", required=false) String token) { return forum.removePost(id, postId, token); }
    @ExceptionHandler(ForumException.class) public ResponseEntity<Map<String, String>> handle(ForumException e) { return ResponseEntity.status(e.status()).body(Map.of("error", e.getMessage())); }
}
