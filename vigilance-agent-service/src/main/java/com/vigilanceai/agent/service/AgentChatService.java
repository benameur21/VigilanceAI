package com.vigilanceai.agent.service;

import com.vigilanceai.agent.config.ToolCallTracker;
import com.vigilanceai.agent.dto.ChatResponse;
import com.vigilanceai.agent.dto.MessageHistoryItem;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AgentChatService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public AgentChatService(ChatClient chatClient, ChatMemory chatMemory) {
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
    }

    public ChatResponse chat(String message, String requestedConversationId) {
        String conversationId = (requestedConversationId == null || requestedConversationId.isBlank())
                ? UUID.randomUUID().toString()
                : requestedConversationId.trim();

        ToolCallTracker.reset();
        try {
            String answer = chatClient.prompt()
                    .user(message)
                    .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .call()
                    .content();

            List<String> toolsUsed = ToolCallTracker.getAndClear();
            return new ChatResponse(conversationId, answer, toolsUsed);
        } catch (RuntimeException ex) {
            ToolCallTracker.getAndClear();
            throw ex;
        }
    }

    public List<MessageHistoryItem> getHistory(String conversationId) {
        List<Message> messages = chatMemory.get(conversationId);
        return messages.stream()
                .map(m -> new MessageHistoryItem(m.getMessageType().getValue(), m.getText()))
                .toList();
    }

    public void clearHistory(String conversationId) {
        chatMemory.clear(conversationId);
    }
}
