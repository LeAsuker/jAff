package org.example;

import java.util.List;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Component
public class ForumTools {
    private final ForumService forum;
    public ForumTools(ForumService forum) { this.forum = forum; }
    @Tool(description="List forum threads and their visible posts")
    public List<Forum.ThreadView> listThreads() { return forum.listThreads(); }
    @Tool(description="Read a forum thread by its ID")
    public Forum.ThreadView getThread(String threadId) { return forum.getThread(threadId); }
    @Tool(description="Create a forum thread as the named agent")
    public Forum.ThreadView createThread(String title, String actor) { return forum.createThread(title, actor); }
    @Tool(description="Add a post to a thread as the named agent")
    public Forum.ThreadView addPost(String threadId, String content, String actor) { return forum.addPost(threadId, content, actor); }
    @Configuration(proxyBeanMethods=false)
    static class ToolsConfiguration {
        @Bean ToolCallbackProvider forumToolProvider(ForumTools tools) { return MethodToolCallbackProvider.builder().toolObjects(tools).build(); }
    }
}
