package com.vigilanceai.agent.config;

import com.vigilanceai.agent.tool.PharmacovigilanceTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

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
            ObjectProvider<SyncMcpToolCallbackProvider> mcpToolsProvider,
            PharmacovigilanceTools localTools
    ) {
        builder
                .defaultSystem(systemPrompt)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build());

        SyncMcpToolCallbackProvider mcpTools = mcpToolsProvider.getIfAvailable();
        if (mcpTools != null) {
            log.info("Attaching MCP tools from SyncMcpToolCallbackProvider to ChatClient.");
            builder.defaultToolCallbacks(mcpTools);
        } else {
            log.info("Attaching local @Tool methods (PharmacovigilanceTools) calling MS2 REST API.");
            builder.defaultTools(localTools);
        }

        return builder.build();
    }
}
