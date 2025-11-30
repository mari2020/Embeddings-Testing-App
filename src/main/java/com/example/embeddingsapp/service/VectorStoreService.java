package com.example.embeddingsapp.service;

import com.example.embeddingsapp.repository.DocumentsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import java.util.Map;

@Service
public class VectorStoreService {

    private static final Logger logger = LoggerFactory.getLogger(VectorStoreService.class);
    private final DocumentsRepository documentsRepository;
    private final OllamaService ollamaService;
    private final java.util.concurrent.Executor ingestionExecutor;

    public VectorStoreService(DocumentsRepository documentsRepository, OllamaService ollamaService, @Qualifier("ingestionExecutor") java.util.concurrent.Executor ingestionExecutor) {
        this.documentsRepository = documentsRepository;
        this.ollamaService = ollamaService;
        this.ingestionExecutor = ingestionExecutor;
    }

    public java.util.concurrent.CompletableFuture<java.util.List<Double>> generateEmbeddingAsync(String model, String content) {
        try {
            // Generate embedding asynchronously on the ingestion executor
            return java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                logger.debug("Async generate embedding for model {}", model);
                return ollamaService.generateEmbedding(model, content);
            }, ingestionExecutor);
        } catch (java.util.concurrent.RejectedExecutionException rex) {
            // Executor was saturated and rejected the task — fall back to synchronous call
            logger.warn("Executor rejected task for model {} — falling back to synchronous embedding generation", model);
            try {
                List<Double> embedding = ollamaService.generateEmbedding(model, content);
                return java.util.concurrent.CompletableFuture.completedFuture(embedding);
            } catch (Exception e) {
                // Wrap synchronous failure in a failed future
                java.util.concurrent.CompletableFuture<java.util.List<Double>> failed = new java.util.concurrent.CompletableFuture<>();
                failed.completeExceptionally(e);
                return failed;
            }
        }
    }

    public void storeEmbedding(String model, String content, String source) {
        String tableName = getTableName(model);
        logger.debug("Generating embedding for model: {} to store in table: {}", model, tableName);
        List<Double> embedding = ollamaService.generateEmbedding(model, content);
        documentsRepository.save(tableName, content, embedding, source);
        logger.debug("Stored embedding in table: {}", tableName);
    }

    public List<Map<String, Object>> search(String model, String query, int topK) {
        String tableName = getTableName(model);
        logger.debug("Generating query embedding for model: {}", model);
        List<Double> queryEmbedding = ollamaService.generateEmbedding(model, query);
        logger.debug("Searching in table: {} with topK: {}", tableName, topK);
        return documentsRepository.search(tableName, queryEmbedding, topK);
    }

    private String getTableName(String model) {
        if (model.contains("nomic")) return "docs_nomic";
        if (model.contains("jina")) return "docs_jina";
        if (model.contains("bge")) return "docs_bge_small";
        if (model.contains("gte")) return "docs_gte_small";
        logger.error("Unknown model: {}", model);
        throw new IllegalArgumentException("Unknown model: " + model);
    }

    // Public helper for controller to know target table for a model
    public String tableNameForModel(String model) {
        return getTableName(model);
    }

    /**
     * Save a batch of documents for a given model (sync, should be called from executor)
     */
    public int saveBatchForModel(String model, List<String> contents, List<List<Double>> embeddings, List<String> sources) {
        String tableName = tableNameForModel(model);
        logger.info("Saving batch ({} items) to {} for model {}", contents.size(), tableName, model);
        int inserted = documentsRepository.batchSave(tableName, contents, embeddings, sources);
        logger.info("Saved batch to {} for model {} — inserted {} rows", tableName, model, inserted);
        return inserted;
    }
}
