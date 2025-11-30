Below is a **clean, complete, professional-quality Requirement Specification Document** for your **Embeddings Testing App** built with **Spring Boot 3.5.8**, **Ollama**, and **Postgres + pgvector**.

This document is the type you can share with:

* Team members
* Leads/managers
* Future contributors
* Yourself as a blueprint

It includes:
✔ Purpose
✔ Scope
✔ Functional requirements
✔ Non-functional requirements
✔ Architecture
✔ Data model
✔ APIs
✔ Workflow
✔ Future enhancements

Everything is structured cleanly.

---

# 📄 **Embeddings Testing App – Requirement Specification Document**

**Version:** 1.0
**Tech Stack:** Spring Boot 3.5.8, Ollama, PostgreSQL + pgvector

---

# 1. **Purpose**

The purpose of the Embeddings Testing App is to:

* Evaluate and compare the performance of multiple **embedding models** (Nomic, Jina, BGE-small, GTE-small, etc.)
* Store document embeddings generated from text datasets (e.g., Spring documentation, tools data, technical notes)
* Perform semantic similarity search using **Postgres + pgvector**
* Analyze accuracy, latency, and relevance of embeddings across models
* Provide a simple and extensible framework to build a future **RAG (Retrieval-Augmented Generation)** system

The application serves as a local testing environment that runs on CPU-only laptops, using **Ollama** for local model inference.

---

# 2. **Scope**

## In Scope:

* Embedding generation using Ollama models
* Storing embeddings in PostgreSQL using pgvector
* Running semantic similarity search
* Comparing results from different embedding models
* Chunking and ingesting text data (e.g., from Spring documentation)
* Simple REST API
* In-memory or PostgreSQL-backed evaluation results
* Support for multiple embedding dimensions via separate tables

## Out of Scope (Future Enhancements):

* Frontend UI dashboard
* Cloud hosting
* Large datasets > 500K documents
* GPU-based acceleration
* RAG integration with LLMs

---

# 3. **High-Level Features**

### ✔ Generate embeddings for text

### ✔ Store embeddings in pgvector tables per model

### ✔ Semantic search using vector similarity

### ✔ Compare retrieval results across models

### ✔ Evaluate model performance quantitatively

### ✔ Load and chunk text documents

### ✔ Provide REST endpoints for automation

### ✔ Log and visualize evaluation results

---

# 4. **Assumptions**

* Only **CPU-only embedding models** will be used
* Ollama is installed locally on port `11434`
* PostgreSQL 18 is installed with **pgvector v0.8.1** enabled
* Text data source includes Spring documentation PDF converted to `.txt`
* The same dataset is used across all embedding models

---

# 5. **Architecture Overview**

```
+------------------------+
|   Client (Postman/UI)  |
+-----------+------------+
            |
            v
+----------------------------+
| Spring Boot 3.5.8 Backend  |
+----------------------------+
| Controllers                |
| Services                   |
| Repositories               |
+-------------+--------------+
              |
     +--------+--------+
     |                 |
     v                 v
+------------+   +----------------+
|   Ollama   |   | PostgreSQL     |
| Embeddings |   | + pgvector     |
+------------+   +----------------+
```

---

# 6. **Components**

## 6.1 Controllers

* **EmbeddingController**
* **SearchController**
* **ComparisonController**
* **DatasetController**

## 6.2 Services

* **OllamaService** – Generate embeddings
* **VectorStoreService** – Insert/search pgvector
* **EvaluationService** – Compare embedding models
* **ChunkingService** – Split text into chunks
* **DatasetLoadService** – Load and process text files

## 6.3 Repositories

* **DocumentsRepository (JDBC Template)**
  Separate repositories for:
* docs_nomic
* docs_jina
* docs_bge_small
* docs_gte_small

---

# 7. **Functional Requirements**

## **FR1: Load Dataset**

* The system shall load `.txt` files from `/dataset/spring/`.
* The system shall chunk text into **300–500 characters** per chunk.

## **FR2: Generate Embeddings**

* The system shall allow embedding generation via REST endpoint.
* The system shall support multiple embedding models:

  * nomic-embed-text
  * jina-embeddings-v2-base
  * bge-small-en
  * gte-small

## **FR3: Store Embeddings**

* Embeddings shall be stored in PostgreSQL pgvector tables.
* Each model shall have its own table due to vector dimension differences.

## **FR4: Semantic Search**

* The system shall support similarity search via:

  ```
  ORDER BY embedding <=> queryVector LIMIT K
  ```

## **FR5: Compare Models**

* The system shall retrieve top-k semantic matches from each model.
* The system shall compute:

  * Cosine similarity
  * Retrieval ranking
  * Model accuracy score
  * Latency

## **FR6: Evaluation Reporting**

* The system shall log:

  * Model name
  * Query
  * Retrieval results
  * Rank positions
  * Response time

## **FR7: Expose REST APIs**

The system shall expose:

1. `/models`
2. `/embed`
3. `/store`
4. `/search`
5. `/batch-ingest`
6. `/compare`
7. `/dataset/load`

## **FR8: Logging**

* The system shall log all model calls and search operations.

---

# 8. **Non-Functional Requirements**

## **NFR1: Performance**

* Embedding generation must complete in ≤ 300ms on CPU.
* Search queries must complete within ≤ 100ms (for ≤ 500 rows).

## **NFR2: Scalability**

* Should scale to:

  * 5000 chunks
  * 10 models
  * 100 queries per evaluation

## **NFR3: Reliability**

* PostgreSQL must persist embeddings durably.
* System must handle JSON and float arrays safely.

## **NFR4: Maintainability**

* Use clean folder structure
* Clear separation of services
* Model-agnostic service layer

## **NFR5: Portability**

* Runs on Windows / Linux / macOS
* Ollama local installation required

---

# 9. **Data Model**

## Table: `docs_nomic`

```sql
id SERIAL PRIMARY KEY,
content TEXT,
embedding vector(768),
source VARCHAR(100)
```

## Table: `docs_jina`

```sql
embedding vector(768)
```

## Table: `docs_bge_small`

```sql
embedding vector(384)
```

## Table: `evaluation_results`

```sql
model_name VARCHAR(50),
query TEXT,
retrieved_text TEXT,
rank INT,
similarity FLOAT,
latency_ms INT,
created_at TIMESTAMP
```

---

# 10. **API Specification**

### **POST /embed**

Generate embedding for given model.

### **POST /store**

Stores text + embedding into correct table.

### **POST /search**

Body:

```json
{ 
  "model": "nomic-embed-text", 
  "query": "what is applicationcontext?", 
  "topK": 5 
}
```

### **POST /batch-ingest**

Load entire dataset folder → chunk → embed → store.

### **POST /compare**

Compare multiple models on same query.

---

# 11. **Workflow Diagrams**

## 11.1 Embedding Storage Flow

```
Dataset → Chunking → For each chunk:
    → call Ollama(model)
    → vector returned
    → insert into pgvector(model_table)
```

## 11.2 Semantic Search Flow

```
query → embed → pgvector search → top-k results → return JSON
```

## 11.3 Model Comparison Flow

```
query → embed using model A → search A table
       → embed using model B → search B table
       → embed using model C → search C table
→ aggregate → scoring → return comparison
```

---

# 12. **Error Handling**

### Handle:

* Missing pgvector extension
* Database connection failure
* Ollama service unavailability
* Incorrect model name
* Unsupported embedding dimension
* Empty query or invalid text

---

# 13. **Future Enhancements**

* Web UI Dashboard
* RAG integration
* Support for long-form chunk embeddings
* Pinecone / Milvus backend
* Model quantization
* Horizontal scaling
* LLM-based evaluation scoring

---


