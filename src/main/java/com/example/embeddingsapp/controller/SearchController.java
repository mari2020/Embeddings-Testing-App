package com.example.embeddingsapp.controller;

import com.example.embeddingsapp.service.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class SearchController {

    private static final Logger logger = LoggerFactory.getLogger(SearchController.class);
    private final VectorStoreService vectorStoreService;

    public SearchController(VectorStoreService vectorStoreService) {
        this.vectorStoreService = vectorStoreService;
    }

    @PostMapping("/store")
    public String store(@RequestBody Map<String, String> request) {
        String model = request.get("model");
        String content = request.get("content");
        String source = request.getOrDefault("source", "manual");
        logger.info("Received request to store content for model: {}, source: {}", model, source);
        vectorStoreService.storeEmbedding(model, content, source);
        logger.info("Successfully stored content for model: {}", model);
        return "Stored successfully";
    }

    @PostMapping("/search")
    public List<Map<String, Object>> search(@RequestBody Map<String, Object> request) {
        String model = (String) request.get("model");
        String query = (String) request.get("query");
        int topK = (int) request.getOrDefault("topK", 5);
        logger.info("Received search request for model: {}, query: '{}', topK: {}", model, query, topK);
        List<Map<String, Object>> results = vectorStoreService.search(model, query, topK);
        logger.info("Found {} results for model: {}", results.size(), model);
        return results;
    }
}
