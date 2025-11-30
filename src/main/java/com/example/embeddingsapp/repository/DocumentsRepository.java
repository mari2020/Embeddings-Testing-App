package com.example.embeddingsapp.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class DocumentsRepository {

    private static final Logger logger = LoggerFactory.getLogger(DocumentsRepository.class);
    private final JdbcTemplate jdbcTemplate;

    public DocumentsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(String tableName, String content, List<Double> embedding, String source) {
        logger.trace("Saving document to table: {}", tableName);

        // Validate embedding length vs expected column dimension for this target table
        int expectedDim = expectedDimensionForTable(tableName);
        if (expectedDim > 0 && embedding.size() != expectedDim) {
            logger.error("Embedding length mismatch: table '{}' expects {} dimensions but model returned {}", tableName, expectedDim, embedding.size());
            throw new IllegalArgumentException(String.format("Embedding dimension mismatch for table %s. Expected %d but got %d.", tableName, expectedDim, embedding.size()));
        }

        String sql = String.format("INSERT INTO %s (content, embedding, source) VALUES (?, ?::vector, ?)", tableName);
        String embeddingStr = embedding.toString().replace(" ", ""); // Ensure no spaces for pgvector format
        jdbcTemplate.update(sql, content, embeddingStr, source);
    }

    /**
     * Batch insert many documents with embeddings into the specified table.
     * Expects that contents.size() == embeddings.size() == sources.size().
     */
    public int batchSave(String tableName, List<String> contents, List<List<Double>> embeddings, List<String> sources) {
        if (contents == null || embeddings == null || sources == null) {
            logger.warn("batchSave called with null lists for table {} — skipping", tableName);
            return 0;
        }
        if (contents.size() != embeddings.size() || contents.size() != sources.size()) {
            throw new IllegalArgumentException("contents, embeddings and sources lists must be the same size");
        }

        logger.debug("Batch saving {} documents to table {}", contents.size(), tableName);
        String sql = String.format("INSERT INTO %s (content, embedding, source) VALUES (?, ?::vector, ?)", tableName);

        try {
            logger.debug("Attempting batch save of {} rows into {}", contents.size(), tableName);
            int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
                @Override
                public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
                    ps.setString(1, contents.get(i));
                    String embStr = embeddings.get(i).toString().replace(" ", "");
                    ps.setString(2, embStr);
                    ps.setString(3, sources.get(i));
                }

                @Override
                public int getBatchSize() {
                    return contents.size();
                }
            });

            int inserted = 0;
            for (int r : results) if (r >= 0) inserted += r;
            logger.info("Batch insert completed for table {} — {} rows inserted ({} result entries)", tableName, inserted, results.length);
            return inserted;
        } catch (Exception ex) {
            logger.error("Batch insert into {} failed: {}", tableName, ex.getMessage(), ex);
            throw ex;
        }
    }

    public List<Map<String, Object>> search(String tableName, List<Double> queryEmbedding, int topK) {
        logger.trace("Searching table: {} with topK: {}", tableName, topK);
        String sql = String.format(
                "SELECT id, content, source, 1 - (embedding <=> ?::vector) as similarity " +
                "FROM %s " +
                "ORDER BY embedding <=> ?::vector " +
                "LIMIT ?", tableName);
        
        // Validate query embedding length to prevent runtime DB errors
        int expectedDim = expectedDimensionForTable(tableName);
        if (expectedDim > 0 && queryEmbedding.size() != expectedDim) {
            logger.error("Query embedding length mismatch: table '{}' expects {} dimensions but query embedding is {}", tableName, expectedDim, queryEmbedding.size());
            throw new IllegalArgumentException(String.format("Query embedding dimension mismatch for table %s. Expected %d but got %d.", tableName, expectedDim, queryEmbedding.size()));
        }

        String embeddingStr = queryEmbedding.toString();

        return jdbcTemplate.queryForList(sql, embeddingStr, embeddingStr, topK);
    }
    
    public void clearTable(String tableName) {
        logger.info("Clearing table: {}", tableName);
        String sql = String.format("TRUNCATE TABLE %s", tableName);
        jdbcTemplate.execute(sql);
    }

    public void saveEvaluationResult(String modelName, String query, String retrievedText, int rank, double similarity, long latencyMs) {
        logger.trace("Saving evaluation result for model: {}", modelName);
        String sql = "INSERT INTO evaluation_results (model_name, query, retrieved_text, rank, similarity, latency_ms) VALUES (?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, modelName, query, retrievedText, rank, similarity, latencyMs);
    }

    /**
     * Return the expected vector dimension for a table. If unknown return -1.
     * Keep this in sync with schema.sql / migrations.
     */
    private int expectedDimensionForTable(String tableName) {
        switch (tableName) {
            case "docs_nomic":
            case "docs_jina":
                return 768;
            case "docs_bge_small":
            case "docs_gte_small":
                return 384;
            default:
                // Unknown table; return -1 to skip validation
                return -1;
        }
    }
}
