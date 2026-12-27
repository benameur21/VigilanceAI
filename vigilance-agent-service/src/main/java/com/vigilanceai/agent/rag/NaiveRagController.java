package com.vigilanceai.agent.rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rag/naive")
public class NaiveRagController {

    private final ChatClient naiveRagChatClient;
    private final VectorStore vectorStore;

    public NaiveRagController(ChatClient.Builder builder, VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        QuestionAnswerAdvisor qaAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(4).build())
                .build();
        this.naiveRagChatClient = builder
                .defaultAdvisors(qaAdvisor)
                .build();
    }

    @PostMapping
    public Map<String, String> ask(@RequestBody Map<String, String> payload) {
        String question = payload.getOrDefault("question", "").trim();
        if (question.isEmpty()) {
            return Map.of("error", "Field 'question' is required.");
        }
        String answer = naiveRagChatClient.prompt()
                .user(question)
                .call()
                .content();
        return Map.of("question", question, "answer", answer == null ? "" : answer);
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "4") int topK
    ) {
        List<Document> docs = vectorStore.similaritySearch(
                SearchRequest.builder().query(query).topK(topK).build()
        );
        return docs.stream()
                .map(d -> Map.<String, Object>of(
                        "source", d.getMetadata().getOrDefault("source", "unknown"),
                        "score", d.getScore() == null ? 0.0 : d.getScore(),
                        "text", d.getText() == null ? "" : d.getText()
                ))
                .toList();
    }
}
