package com.vigilanceai.rag.mcp;

import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class KnowledgeMcpTools {

    private final VectorStore vectorStore;

    public KnowledgeMcpTools(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @McpTool(
            name = "searchKnowledgeBase",
            description = "Semantic search over the VigilanceAI pharmacovigilance documentary knowledge base " +
                    "(safety monographs, drug interactions, INR thresholds, expedited reporting rules, ADR triage SOP, " +
                    "and newly uploaded PDF/TXT documents). Optionally filter by category ('monograph', 'sop', or 'guideline'). " +
                    "Always cite the returned source filename and PDF page number in your final answer. " +
                    "Use when the user asks about clinical guidelines, mechanisms, drug interactions, risk profiles, or reporting SOPs. " +
                    "Do NOT use for counting or listing structured ADR patient cases stored in MySQL (use the data MCP tools on port 9090 instead). " +
                    "Do NOT use for greetings or off-topic questions unrelated to pharmacovigilance."
    )
    public Map<String, Object> searchKnowledgeBase(
            @McpToolParam(description = "Focused search query in English describing the pharmacovigilance concept, drug, or guideline", required = true)
            String query,
            @McpToolParam(description = "Optional metadata category filter: 'monograph', 'sop', or 'guideline'", required = false)
            String category,
            @McpToolParam(description = "Maximum number of document chunks to return (default 4, range 1 to 8)", required = false)
            Integer topK
    ) {
        int k = (topK == null || topK < 1) ? 4 : Math.min(topK, 8);
        SearchRequest.Builder requestBuilder = SearchRequest.builder()
                .query(query)
                .topK(k);

        if (category != null && !category.isBlank()) {
            String cat = category.trim().toLowerCase();
            if ("monograph".equals(cat) || "sop".equals(cat) || "guideline".equals(cat)) {
                requestBuilder.filterExpression("category == '" + cat + "'");
            }
        }

        List<Document> matches = vectorStore.similaritySearch(requestBuilder.build());

        Set<String> sources = new LinkedHashSet<>();
        List<Map<String, Object>> excerpts = matches.stream()
                .map(d -> {
                    String source = String.valueOf(d.getMetadata().getOrDefault("source", "unknown"));
                    Object page = d.getMetadata().getOrDefault("page_number", "N/A");
                    String docCategory = String.valueOf(d.getMetadata().getOrDefault("category", "guideline"));
                    double score = d.getScore() == null ? 0.0 : Math.round(d.getScore() * 1000.0) / 1000.0;
                    String citation = "N/A".equals(String.valueOf(page)) ? source : source + " (p. " + page + ")";
                    sources.add(citation);
                    return Map.<String, Object>of(
                            "source", source,
                            "category", docCategory,
                            "page", String.valueOf(page),
                            "score", score,
                            "content", d.getText() == null ? "" : d.getText()
                    );
                })
                .toList();

        return Map.of(
                "query", query,
                "categoryFilter", category == null ? "" : category,
                "count", excerpts.size(),
                "sources", List.copyOf(sources),
                "excerpts", excerpts
        );
    }
}
