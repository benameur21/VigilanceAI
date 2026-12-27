package com.vigilanceai.rag.controller;

import com.vigilanceai.rag.service.RagIngestionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final RagIngestionService ingestionService;

    public DocumentController(RagIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @GetMapping
    public List<Map<String, Object>> listDocuments() {
        return ingestionService.getIndexedDocuments();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", defaultValue = "guideline") String category
    ) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ingestionService.ingestUploadedFile(file, category));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to index document: " + ex.getMessage()));
        }
    }
}
