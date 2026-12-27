package com.vigilanceai.agent.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class ChatClientConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatClientConfig.class);

    @Bean
    public ChatMemory chatMemory(@Value("${vigilance.agent.memory.max-messages:20}") int maxMessages) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(maxMessages)
                .build();
    }

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder builder,
            ChatMemory chatMemory,
            @Value("classpath:prompts/system-prompt.st") Resource systemPrompt,
            SyncMcpToolCallbackProvider mcpTools
    ) {
        ToolCallback[] rawCallbacks = mcpTools.getToolCallbacks();
        List<String> toolNames = Arrays.stream(rawCallbacks)
                .map(cb -> cb.getToolDefinition().name())
                .toList();
        log.info("Auto-discovered {} MCP tool(s): {}", rawCallbacks.length, toolNames);

        ToolCallback[] trackedCallbacks = Arrays.stream(rawCallbacks)
                .map(this::wrapWithTracker)
                .toArray(ToolCallback[]::new);

        return builder
                .defaultSystem(systemPrompt)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(trackedCallbacks)
                .build();
    }

    private ToolCallback wrapWithTracker(ToolCallback delegate) {
        String name = delegate.getToolDefinition().name();
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return delegate.getToolDefinition();
            }

            @Override
            public String call(String toolInput) {
                ToolCallTracker.record(name);
                return delegate.call(toolInput);
            }

            @Override
            public String call(String toolInput, ToolContext toolContext) {
                ToolCallTracker.record(name);
                return delegate.call(toolInput, toolContext);
            }
        };
    }
}
