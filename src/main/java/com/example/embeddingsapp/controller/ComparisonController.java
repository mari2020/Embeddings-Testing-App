package com.example.embeddingsapp.controller;

import com.example.embeddingsapp.service.EvaluationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/compare")
public class ComparisonController {

    private static final Logger logger = LoggerFactory.getLogger(ComparisonController.class);
    private final EvaluationService evaluationService;

    public ComparisonController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping
    public Map<String, Object> compare(@RequestBody Map<String, Object> request) {
        String query = (String) request.get("query");
        List<String> models = (List<String>) request.get("models");
        int topK = (int) request.getOrDefault("topK", 5);
        logger.info("Received comparison request for query: '{}', models: {}, topK: {}", query, models, topK);
        Map<String, Object> results = evaluationService.compareModels(query, models, topK);
        logger.info("Comparison completed for {} models", models.size());
        return results;
    }
}
