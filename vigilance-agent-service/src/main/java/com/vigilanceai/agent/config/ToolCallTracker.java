package com.vigilanceai.agent.config;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Per-request tracker recording which MCP tools were invoked during a chat turn.
 */
public final class ToolCallTracker {

    private static final ThreadLocal<Set<String>> CALLED_TOOLS = ThreadLocal.withInitial(LinkedHashSet::new);

    private ToolCallTracker() {
    }

    public static void reset() {
        CALLED_TOOLS.get().clear();
    }

    public static void record(String toolName) {
        if (toolName != null && !toolName.isBlank()) {
            CALLED_TOOLS.get().add(toolName);
        }
    }

    public static List<String> getAndClear() {
        List<String> result = new ArrayList<>(CALLED_TOOLS.get());
        CALLED_TOOLS.remove();
        return result;
    }
}
