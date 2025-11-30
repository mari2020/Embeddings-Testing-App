package com.example.embeddingsapp.service;

import com.example.embeddingsapp.repository.DocumentsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EvaluationService {

    private static final Logger logger = LoggerFactory.getLogger(EvaluationService.class);
    private final VectorStoreService vectorStoreService;
    private final DocumentsRepository documentsRepository;

    public EvaluationService(VectorStoreService vectorStoreService, DocumentsRepository documentsRepository) {
        this.vectorStoreService = vectorStoreService;
        this.documentsRepository = documentsRepository;
    }

    public Map<String, Object> compareModels(String query, List<String> models, int topK) {
        logger.info("Starting model comparison for query: '{}' across {} models", query, models.size());
        Map<String, Object> results = new HashMap<>();

        for (String model : models) {
            logger.info("Evaluating model: {}", model);
            long startTime = System.currentTimeMillis();
            List<Map<String, Object>> searchResults = vectorStoreService.search(model, query, topK);
            long endTime = System.currentTimeMillis();
            long latency = endTime - startTime;

            List<Map<String, Object>> modelResults = new ArrayList<>();
            int rank = 1;
            for (Map<String, Object> result : searchResults) {
                String content = (String) result.get("content");
                Double similarity = ((Number) result.get("similarity")).doubleValue();

                documentsRepository.saveEvaluationResult(model, query, content, rank, similarity, latency);
                
                Map<String, Object> resultEntry = new HashMap<>(result);
                resultEntry.put("rank", rank);
                modelResults.add(resultEntry);
                rank++;
            }

            Map<String, Object> modelMetrics = new HashMap<>();
            modelMetrics.put("latency_ms", latency);
            modelMetrics.put("results", modelResults);
            results.put(model, modelMetrics);
            logger.info("Completed evaluation for model: {}. Latency: {}ms", model, latency);
        }

        return results;
    }
}
