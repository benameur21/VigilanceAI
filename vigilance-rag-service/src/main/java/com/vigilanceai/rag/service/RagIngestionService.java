package com.vigilanceai.rag.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class RagIngestionService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RagIngestionService.class);

    private final SimpleVectorStore vectorStore;
    private final File storeFile;
    private final File manifestFile;
    private final Path uploadsDir;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<Map<String, Object>> indexedDocs = new CopyOnWriteArrayList<>();

    public RagIngestionService(
            SimpleVectorStore vectorStore,
            @Value("${vigilance.rag.store-path:data/vector-store.json}") String storePath,
            @Value("${vigilance.rag.uploads-dir:data/uploads}") String uploadsPath
    ) {
        this.vectorStore = vectorStore;
        this.storeFile = new File(storePath);
        this.manifestFile = new File(storeFile.getParentFile() == null ? new File("data") : storeFile.getParentFile(),
                "indexed-docs.json");
        this.uploadsDir = Path.of(uploadsPath);
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (storeFile.exists() && storeFile.length() > 0) {
                vectorStore.load(storeFile);
                loadManifest();
                log.info("Loaded persisted VectorStore from {} ({} indexed document(s)).",
                        storeFile.getPath(), indexedDocs.size());
                return;
            }

            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath*:docs/*.*");
            List<Document> allChunks = new ArrayList<>();

            for (Resource resource : resources) {
                String filename = resource.getFilename();
                if (filename == null || !isSupported(filename)) {
                    continue;
                }
                String category = inferCategory(filename);
                List<Document> chunks = loadAndChunk(resource, filename, category);
                allChunks.addAll(chunks);
                recordDocument(filename, "classpath", category, chunks.size());
                log.info("Prepared {} chunk(s) from {} [category={}]", chunks.size(), filename, category);
            }

            if (allChunks.isEmpty()) {
                log.warn("No TXT/PDF documents found in classpath*:docs/. VectorStore is empty.");
                return;
            }

            vectorStore.add(allChunks);
            persistAll();
            log.info("RAG MCP ingestion complete: {} chunk(s) indexed and saved to {}.",
                    allChunks.size(), storeFile.getPath());
        } catch (Exception ex) {
            log.error("Failed to ingest/load VectorStore (is Ollama running with nomic-embed-text?): {}",
                    ex.getMessage());
        }
    }

    public Map<String, Object> ingestUploadedFile(MultipartFile file, String requestedCategory) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty.");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !isSupported(originalName)) {
            throw new IllegalArgumentException("Only .pdf and .txt files are supported.");
        }
        String safeName = Path.of(originalName).getFileName().toString();
        String category = normalizeCategory(requestedCategory);

        Files.createDirectories(uploadsDir);
        Path targetPath = uploadsDir.resolve(safeName);
        byte[] bytes = file.getBytes();
        Files.write(targetPath, bytes);

        Resource resource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return safeName;
            }
        };

        List<Document> chunks = loadAndChunk(resource, safeName, category);
        vectorStore.add(chunks);
        recordDocument(safeName, "upload", category, chunks.size());
        persistAll();

        log.info("Live-indexed uploaded file '{}' [category={}] ({} chunks).", safeName, category, chunks.size());
        return Map.of(
                "filename", safeName,
                "category", category,
                "chunksAdded", chunks.size(),
                "status", "INDEXED",
                "indexedAt", Instant.now().toString()
        );
    }

    public List<Map<String, Object>> getIndexedDocuments() {
        return List.copyOf(indexedDocs);
    }

    private List<Document> loadAndChunk(Resource resource, String filename, String category) {
        List<Document> loaded;
        if (filename.toLowerCase().endsWith(".pdf")) {
            loaded = new PagePdfDocumentReader(resource).get();
        } else {
            TextReader reader = new TextReader(resource);
            reader.getCustomMetadata().put("source", filename);
            reader.getCustomMetadata().put("page_number", "N/A");
            reader.getCustomMetadata().put("category", category);
            loaded = reader.get();
        }
        for (Document doc : loaded) {
            doc.getMetadata().putIfAbsent("source", filename);
            doc.getMetadata().putIfAbsent("page_number", "N/A");
            doc.getMetadata().put("category", category);
        }
        TokenTextSplitter splitter = new TokenTextSplitter();
        return splitter.apply(loaded);
    }

    private String inferCategory(String filename) {
        String lower = filename.toLowerCase();
        if (lower.contains("sop")) {
            return "sop";
        }
        if (lower.contains("monograph") || lower.contains("risks") || lower.contains("interactions")) {
            return "monograph";
        }
        return "guideline";
    }

    private String normalizeCategory(String requested) {
        if (requested == null || requested.isBlank()) {
            return "guideline";
        }
        String normalized = requested.trim().toLowerCase();
        return switch (normalized) {
            case "monograph", "sop", "guideline" -> normalized;
            default -> "guideline";
        };
    }

    private boolean isSupported(String filename) {
        String lower = filename.toLowerCase();
        return lower.endsWith(".pdf") || lower.endsWith(".txt");
    }

    private void recordDocument(String filename, String origin, String category, int chunkCount) {
        indexedDocs.removeIf(d -> filename.equals(d.get("filename")));
        indexedDocs.add(Map.of(
                "filename", filename,
                "type", filename.toLowerCase().endsWith(".pdf") ? "PDF" : "TXT",
                "origin", origin,
                "category", category,
                "chunks", chunkCount,
                "indexedAt", Instant.now().toString()
        ));
    }

    private void persistAll() throws IOException {
        File parent = storeFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        vectorStore.save(storeFile);
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(manifestFile, indexedDocs);
    }

    private void loadManifest() {
        if (!manifestFile.exists() || manifestFile.length() == 0) {
            return;
        }
        try {
            List<Map<String, Object>> loaded = objectMapper.readValue(manifestFile, new TypeReference<>() {});
            indexedDocs.clear();
            indexedDocs.addAll(loaded);
        } catch (IOException ex) {
            log.warn("Could not read manifest {}: {}", manifestFile.getPath(), ex.getMessage());
        }
    }
}
