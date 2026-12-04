package org.example;

import java.util.ArrayList;
import java.util.List;

public final class Forum {
    private Forum() {}
    public sealed interface Event permits ThreadCreated, PostAdded, PostRemoved {}
    public record ThreadCreated(String title, String actor) implements Event {}
    public record PostAdded(String postId, String content, String actor) implements Event {}
    public record PostRemoved(String postId, String actor) implements Event {}
    public record Post(String id, String content, String actor) {}
    public record ThreadView(String id, String title, String actor, long version, List<Post> posts) {
        public ThreadView { posts = List.copyOf(posts); }
    }
    public static ThreadView apply(ThreadView state, String id, long version, Event event) {
        return switch (event) {
            case ThreadCreated e -> new ThreadView(id, e.title(), e.actor(), version, List.of());
            case PostAdded e -> {
                var posts = new ArrayList<>(state.posts());
                posts.add(new Post(e.postId(), e.content(), e.actor()));
                yield new ThreadView(id, state.title(), state.actor(), version, posts);
            }
            case PostRemoved e -> new ThreadView(id, state.title(), state.actor(), version,
                    state.posts().stream().filter(p -> !p.id().equals(e.postId())).toList());
        };
    }
}
