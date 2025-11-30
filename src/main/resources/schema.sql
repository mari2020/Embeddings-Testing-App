CREATE EXTENSION IF NOT EXISTS vector;

-- Table for Nomic Embed Text (768 dimensions)
CREATE TABLE IF NOT EXISTS docs_nomic (
    id SERIAL PRIMARY KEY,
    content TEXT,
    embedding vector(768),
    source VARCHAR(255)
);

-- Table for Jina Embeddings v2 Base (768 dimensions)
CREATE TABLE IF NOT EXISTS docs_jina (
    id SERIAL PRIMARY KEY,
    content TEXT,
    embedding vector(768),
    source VARCHAR(255)
);

-- Table for BGE Small EN (384 dimensions)
CREATE TABLE IF NOT EXISTS docs_bge_small (
    id SERIAL PRIMARY KEY,
    content TEXT,
    embedding vector(384),
    source VARCHAR(255)
);

-- Table for GTE Small (384 dimensions)
CREATE TABLE IF NOT EXISTS docs_gte_small (
    id SERIAL PRIMARY KEY,
    content TEXT,
    embedding vector(384),
    source VARCHAR(255)
);

-- Table for Evaluation Results
CREATE TABLE IF NOT EXISTS evaluation_results (
    id SERIAL PRIMARY KEY,
    model_name VARCHAR(50),
    query TEXT,
    retrieved_text TEXT,
    rank INT,
    similarity FLOAT,
    latency_ms INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
