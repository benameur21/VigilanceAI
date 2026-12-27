package com.vigilanceai.agent.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RagIngestionService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RagIngestionService.class);

    private final VectorStore vectorStore;

    public RagIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath*:docs/*.*");

            List<Document> rawDocuments = new ArrayList<>();
            for (Resource resource : resources) {
                String filename = resource.getFilename();
                if (filename == null) {
                    continue;
                }
                List<Document> loaded;
                if (filename.toLowerCase().endsWith(".pdf")) {
                    loaded = new PagePdfDocumentReader(resource).get();
                } else if (filename.toLowerCase().endsWith(".txt")) {
                    TextReader reader = new TextReader(resource);
                    reader.getCustomMetadata().put("source", filename);
                    loaded = reader.get();
                } else {
                    continue;
                }
                for (Document doc : loaded) {
                    doc.getMetadata().putIfAbsent("source", filename);
                }
                rawDocuments.addAll(loaded);
                log.info("Loaded {} section(s) from {}", loaded.size(), filename);
            }

            if (rawDocuments.isEmpty()) {
                log.warn("No TXT/PDF documents found in classpath*:docs/. VectorStore is empty.");
                return;
            }

            TokenTextSplitter splitter = new TokenTextSplitter();
            List<Document> chunks = splitter.apply(rawDocuments);
            vectorStore.add(chunks);

            log.info("Naive RAG ingestion complete: {} document(s) -> {} chunk(s) stored in VectorStore.",
                    rawDocuments.size(), chunks.size());
        } catch (Exception ex) {
            log.error("Failed to ingest documents into VectorStore (is Ollama running with nomic-embed-text?): {}",
                    ex.getMessage());
        }
    }
}
