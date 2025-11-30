package com.example.embeddingsapp.controller;

import com.example.embeddingsapp.model.ChunkingStrategy;
import com.example.embeddingsapp.service.ChunkingService;
import com.example.embeddingsapp.service.DatasetLoadService;
import com.example.embeddingsapp.service.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import com.example.embeddingsapp.service.TokenUtil;

@RestController
public class DatasetController {

    private static final Logger logger = LoggerFactory.getLogger(DatasetController.class);

    private final DatasetLoadService datasetLoadService;
    private final ChunkingService chunkingService;
    private final VectorStoreService vectorStoreService;
    private final TokenUtil tokenUtil;

    @org.springframework.beans.factory.annotation.Value("${ingestion.db.batch-size:50}")
    private int ingestionBatchSize;

    public DatasetController(DatasetLoadService datasetLoadService, ChunkingService chunkingService, VectorStoreService vectorStoreService, TokenUtil tokenUtil) {
        this.datasetLoadService = datasetLoadService;
        this.chunkingService = chunkingService;
        this.vectorStoreService = vectorStoreService;
        this.tokenUtil = tokenUtil;
    }

    @PostMapping("/ingest-file")
        public String ingestFile(
            @RequestParam("file") MultipartFile file, 
            @RequestParam("models") List<String> models,
            @RequestParam(value = "strategy", defaultValue = "FIXED_SIZE") ChunkingStrategy strategy,
            @RequestParam(value = "tokenTarget", required = false) Integer tokenTarget,
            @RequestParam(value = "charsPerToken", defaultValue = "4.0") Double charsPerToken) {
        
        if (models == null || models.isEmpty()) {
            return "No models specified.";
        }
        try {
            String content = new String(file.getBytes());
            List<String> chunks;
            if (tokenTarget != null && tokenTarget > 0) {
                chunks = chunkingService.chunkTextByTokenTarget(content, strategy, tokenTarget, charsPerToken);
            } else {
                chunks = chunkingService.chunkText(content, strategy);
            }
            String source = file.getOriginalFilename();
            int totalChunks = 0;

            logger.info("Starting ingestion for file: {} with {} chunks (Strategy: {}) across {} models", source, chunks.size(), strategy, models.size());

            long startTime = System.nanoTime();

            // Sequential processing for safety / predictability: chunk -> model -> sync embedding + save
            for (String chunk : chunks) {
                for (String model : models) {
                    try {
                        vectorStoreService.storeEmbedding(model, chunk, source);
                    } catch (Exception e) {
                        logger.error("Error storing chunk for model {}: {}", model, e.getMessage());
                        Throwable cause = e.getCause();
                        while (cause != null) {
                            logger.error("Caused by: {}", cause.getMessage());
                            cause = cause.getCause();
                        }
                    }
                }
                totalChunks++;
                if (totalChunks % 5 == 0) {
                    logger.info("Processed {}/{} chunks...", totalChunks, chunks.size());
                }
            }

            long endTime = System.nanoTime();
            long durationMs = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(endTime - startTime);
            logger.info("Ingestion complete for file: {} — total chunks {} processed across {} models in {} ms", source, totalChunks, models.size(), durationMs);
            return "Ingestion complete. Processed file '" + source + "' into " + chunks.size() + " chunks (Strategy: " + strategy + ") for " + models.size() + " models in " + durationMs + " ms.";
        } catch (IOException e) {
            logger.error("Error reading file", e);
            return "Error reading file: " + e.getMessage();
        }
    }

    /**
     * Debug endpoint — return chunking statistics and token estimates for a given text and strategy.
     * You can POST a JSON body like: { "text": "...", "strategy": "HYBRID", "charsPerToken": 4 }
     */
    @PostMapping("/debug/chunk-stats")
    public Map<String, Object> chunkStats(@RequestBody Map<String, Object> request) {
        String text = (String) request.getOrDefault("text", "");
        String strategyStr = (String) request.getOrDefault("strategy", "FIXED_SIZE");
        double charsPerToken = ((Number) request.getOrDefault("charsPerToken", 4)).doubleValue();
        ChunkingStrategy strategy = ChunkingStrategy.valueOf(strategyStr);

        List<String> chunks = chunkingService.chunkText(text, strategy);
        List<Integer> chunkTokenCounts = tokenUtil.estimateTokensForChunks(chunks, charsPerToken);

        int totalChars = text.length();
        int totalTokensEstimate = tokenUtil.estimateTokens(text, charsPerToken);

        return Map.of(
                "strategy", strategy,
                "originalChars", totalChars,
                "originalTokensEstimated", totalTokensEstimate,
                "chunksCount", chunks.size(),
                "perChunkChars", chunks.stream().map(String::length).toList(),
                "perChunkTokensEstimated", chunkTokenCounts
        );
    }

    /**
     * Admin helper: write a single synthetic row into the model's table to verify DB writes and logs.
     * Use e.g. POST /admin/test-batch-write?model=nomic-embed-text
     */
    @PostMapping("/admin/test-batch-write")
    public Map<String, Object> testBatchWrite(@RequestParam("model") String model) {
        // choose dimension by model name
        int dim = 768;
        if (model.contains("bge") || model.contains("gte")) dim = 384;

        List<String> contents = java.util.List.of("__admin_test_row__");
        List<String> sources = java.util.List.of("admin-test");
        List<Double> emb = new java.util.ArrayList<>(java.util.Collections.nCopies(dim, 0.0));
        List<List<Double>> embeddings = java.util.List.of(emb);

        try {
            int inserted = vectorStoreService.saveBatchForModel(model, contents, embeddings, sources);
            return Map.of("status", "ok", "inserted", inserted);
        } catch (Exception e) {
            logger.error("admin test-batch-write failed for model {}: {}", model, e.getMessage(), e);
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @PostMapping("/batch-ingest")
    public String batchIngest(@RequestBody Map<String, Object> request) {
        List<String> models = (List<String>) request.get("models");
        String datasetPath = (String) request.getOrDefault("path", "dataset/spring/");
        String strategyStr = (String) request.getOrDefault("strategy", "FIXED_SIZE");
        Integer tokenTarget = request.containsKey("tokenTarget") ? ((Number) request.get("tokenTarget")).intValue() : null;
        Double charsPerToken = request.containsKey("charsPerToken") ? ((Number) request.get("charsPerToken")).doubleValue() : 4.0;
        ChunkingStrategy strategy = ChunkingStrategy.valueOf(strategyStr);

        if (models == null || models.isEmpty()) {
            return "No models specified.";
        }

        try {
            List<Path> files = datasetLoadService.loadTextFiles(datasetPath);
            int totalFilesProcessed = 0;
            int totalChunks = 0;

            long overallStart = System.nanoTime();

            for (Path file : files) {
                String content = datasetLoadService.readFileContent(file);
                List<String> chunks;
                if (tokenTarget != null && tokenTarget > 0) {
                    chunks = chunkingService.chunkTextByTokenTarget(content, strategy, tokenTarget, charsPerToken);
                } else {
                    chunks = chunkingService.chunkText(content, strategy);
                }
                String source = file.getFileName().toString();

                long fileStart = System.nanoTime();

                // Sequential per-file processing (chunk -> model -> sync save)
                for (String chunk : chunks) {
                    for (String model : models) {
                        try {
                            vectorStoreService.storeEmbedding(model, chunk, source);
                        } catch (Exception e) {
                            logger.error("Error storing chunk for model {}: {}", model, e.getMessage());
                        }
                    }
                    totalChunks++;
                    if (totalChunks % 10 == 0) {
                        logger.info("Processed {}/{} chunks overall...", totalChunks, totalChunks + 0); // rough progress
                    }
                }

                long fileEnd = System.nanoTime();
                logger.info("File {} processed in {} ms", source, java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(fileEnd - fileStart));
                totalFilesProcessed++;
            }

            long overallEnd = System.nanoTime();
            long totalMs = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(overallEnd - overallStart);
            return "Ingestion complete. Processed " + totalFilesProcessed + " files and " + totalChunks + " chunks (Strategy: " + strategy + ") for " + models.size() + " models in " + totalMs + " ms.";

        } catch (IOException e) {
            return "Error loading dataset: " + e.getMessage();
        }
    }
}
