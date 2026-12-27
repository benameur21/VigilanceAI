package com.vigilanceai.agent.dto;

import java.util.List;

public record ChatResponse(
        String conversationId,
        String answer,
        List<String> toolsUsed
) {
}
