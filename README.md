# Embeddings Testing App

This is a Spring Boot application for testing and comparing different embedding models using Ollama and PostgreSQL (pgvector).

## Prerequisites

1.  **Java 21**
2.  **Maven**
3.  **PostgreSQL 18+** with `pgvector` extension installed.
4.  **Ollama** running locally on port `11434`.

## Setup

1.  **Database**:
    Ensure PostgreSQL is running and create a database named `embeddings_db`.
    The application will automatically run `schema.sql` to create the necessary tables.

2.  **Ollama**:
    Pull the models you want to test:
    ```bash
    ollama pull nomic-embed-text
    ollama pull jina/jina-embeddings-v2-base-en
    ollama pull bge-m3 # or bge-small
    # etc.
    ```

3.  **Configuration**:
    Update `src/main/resources/application.properties` if your database credentials or Ollama URL differ.

## Running the Application

```bash
mvn spring-boot:run
```

## API Usage

### 1. Ingest Dataset
Load text files from `dataset/spring/`, chunk them, and generate embeddings for specified models.

**POST** `/batch-ingest`
```json
{
  "models": ["nomic-embed-text", "jina-embeddings-v2-base-en"],
  "path": "dataset/spring/"
}
```

### 2. Search
Perform a semantic search using a specific model.

**POST** `/search`
```json
{
  "model": "nomic-embed-text",
  "query": "What is Dependency Injection?",
  "topK": 3
}
```

### 3. Compare Models
Compare search results from multiple models for the same query.

**POST** `/compare`
```json
{
  "query": "What is ApplicationContext?",
  "models": ["nomic-embed-text", "jina-embeddings-v2-base-en"],
  "topK": 5
}
```

### 4. Generate Embedding (Debug)
**POST** `/embed`
```json
{
  "model": "nomic-embed-text",
  "text": "Hello world"
}
```

## Project Structure

-   `src/main/resources/schema.sql`: Database schema.
-   `com.example.embeddingsapp.service`: Core logic (Ollama, Chunking, VectorStore).
-   `com.example.embeddingsapp.controller`: REST endpoints.
-   `com.example.embeddingsapp.repository`: JDBC repository for vector operations.
