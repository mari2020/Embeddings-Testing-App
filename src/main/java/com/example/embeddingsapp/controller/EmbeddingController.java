package com.example.embeddingsapp.controller;

import com.example.embeddingsapp.service.OllamaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/embed")
public class EmbeddingController {

    private static final Logger logger = LoggerFactory.getLogger(EmbeddingController.class);
    private final OllamaService ollamaService;

    public EmbeddingController(OllamaService ollamaService) {
        this.ollamaService = ollamaService;
    }

    @PostMapping
    public Map<String, Object> generateEmbedding(@RequestBody Map<String, String> request) {
        String model = request.get("model");
        String text = request.get("text");
        logger.info("Received request to generate embedding for model: {}", model);
        List<Double> embedding = ollamaService.generateEmbedding(model, text);
        logger.info("Generated embedding of size: {}", embedding.size());
        return Map.of("model", model, "embedding", embedding);
    }
}
