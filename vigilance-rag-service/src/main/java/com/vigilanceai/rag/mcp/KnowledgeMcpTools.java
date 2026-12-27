package com.vigilanceai.rag.mcp;

import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class KnowledgeMcpTools {

    private final VectorStore vectorStore;

    public KnowledgeMcpTools(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @McpTool(
            name = "searchKnowledgeBase",
            description = "Semantic search over the VigilanceAI pharmacovigilance documentary knowledge base " +
                    "(safety monographs for Amoxicillin, Ibuprofen, Warfarin, Metformin, Atorvastatin, drug interactions, " +
                    "INR thresholds, expedited reporting rules, and the 5-step ADR triage SOP). " +
                    "Use when the user asks about clinical guidelines, mechanisms, drug interactions, risk profiles, or reporting SOPs. " +
                    "Do NOT use for counting or listing structured ADR patient cases stored in MySQL (use the data MCP tools on port 9090 instead). " +
                    "Do NOT use for greetings or off-topic questions unrelated to pharmacovigilance."
    )
    public Map<String, Object> searchKnowledgeBase(
            @McpToolParam(description = "Focused search query in English describing the pharmacovigilance concept, drug, or guideline", required = true)
            String query,
            @McpToolParam(description = "Maximum number of document chunks to return (default 4, range 1 to 8)", required = false)
            Integer topK
    ) {
        int k = (topK == null || topK < 1) ? 4 : Math.min(topK, 8);
        List<Document> matches = vectorStore.similaritySearch(
                SearchRequest.builder().query(query).topK(k).build()
        );
        List<Map<String, Object>> excerpts = matches.stream()
                .map(d -> Map.<String, Object>of(
                        "source", d.getMetadata().getOrDefault("source", "unknown"),
                        "score", d.getScore() == null ? 0.0 : d.getScore(),
                        "content", d.getText() == null ? "" : d.getText()
                ))
                .toList();
        return Map.of(
                "query", query,
                "count", excerpts.size(),
                "excerpts", excerpts
        );
    }
}
