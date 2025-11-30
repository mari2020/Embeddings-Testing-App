package com.example.embeddingsapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

@Service
public class OllamaService {

    private static final Logger logger = LoggerFactory.getLogger(OllamaService.class);
    private final RestClient restClient;

    public OllamaService(@Value("${spring.ai.ollama.base-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public List<Double> generateEmbedding(String model, String text) {
        logger.debug("Calling Ollama API for model: {}", model);
        Map<String, Object> request = Map.of(
                "model", model,
                "prompt", text
        );

        Map response = restClient.post()
                .uri("/api/embeddings")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(Map.class);

        if (response != null && response.containsKey("embedding")) {
            List<Double> embedding = (List<Double>) response.get("embedding");
            logger.debug("Ollama returned embedding of size: {}", embedding.size());
            return embedding;
        } else {
            logger.error("Failed to generate embedding for model: {}", model);
            throw new RuntimeException("Failed to generate embedding for model: " + model);
        }
    }
}
