# Task List for Embeddings Testing App

## 1. Project Initialization & Configuration
- [x] **Initialize Spring Boot Project**
    - [x] Verify `pom.xml` dependencies (Spring Boot 3.5.8, Spring AI Ollama, PostgreSQL, JDBC, Lombok).
    - [x] Configure `application.properties` (Database connection, Ollama base URL).
- [x] **Database Setup**
    - [x] Create `schema.sql` to enable `pgvector` extension.
    - [x] Create tables for each model: `docs_nomic`, `docs_jina`, `docs_bge_small`, `docs_gte_small`.
    - [x] Create `evaluation_results` table.

## 2. Core Services Implementation
- [x] **Ollama Integration**
    - [x] Implement `OllamaService` to generate embeddings using `OllamaChatModel` or `OllamaEmbeddingModel`.
- [x] **Text Processing**
    - [x] Implement `ChunkingService` to split text into 300-500 char chunks.
    - [x] Implement `DatasetLoadService` to read `.txt` files from `dataset/spring/`.
- [x] **Vector Storage & Retrieval**
    - [x] Implement `VectorStoreService` to handle INSERT and SELECT queries for specific tables.
    - [x] Create `DocumentsRepository` (using `JdbcClient` or `JdbcTemplate`) to handle dynamic table operations.

## 3. API Implementation
- [x] **Ingestion API**
    - [x] `POST /batch-ingest`: Trigger dataset loading, chunking, embedding, and storage.
    - [x] `POST /store`: Store individual text/embedding.
- [x] **Search API**
    - [x] `POST /search`: Semantic search endpoint.
    - [x] `POST /embed`: Generate embedding endpoint.
- [x] **Evaluation API**
    - [x] `POST /compare`: Compare results across models.
    - [x] Implement `EvaluationService` to compute metrics (similarity, latency).

## 4. Testing & Verification
- [x] **Verify Database**: Check if tables are created and vectors are stored.
- [x] **Verify Search**: Run queries and check relevance.
- [x] **Verify Comparison**: Ensure multiple models return results.

## 5. Documentation
- [x] Update `README.md` with usage instructions.

