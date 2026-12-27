package com.vigilanceai.agent.controller;

import com.vigilanceai.agent.dto.ChatRequest;
import com.vigilanceai.agent.dto.ChatResponse;
import com.vigilanceai.agent.dto.MessageHistoryItem;
import com.vigilanceai.agent.service.AgentChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class AgentChatController {

    private final AgentChatService agentChatService;

    public AgentChatController(AgentChatService agentChatService) {
        this.agentChatService = agentChatService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return agentChatService.chat(request.message(), request.conversationId());
    }

    @GetMapping("/{conversationId}/history")
    public List<MessageHistoryItem> getHistory(@PathVariable String conversationId) {
        return agentChatService.getHistory(conversationId);
    }

    @DeleteMapping("/{conversationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearHistory(@PathVariable String conversationId) {
        agentChatService.clearHistory(conversationId);
    }
}
