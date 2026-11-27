-- MAIP RAG schema for PostgreSQL WITHOUT pgvector extension
-- Use on PostgreSQL 14+ when pgvector is not available.
-- Embeddings stored as JSON arrays; app computes cosine similarity in Java.
-- Full-text search uses built-in tsvector (no extension required).

CREATE TABLE IF NOT EXISTS knowledge_documents (
    id              UUID PRIMARY KEY,
    title           VARCHAR(500) NOT NULL,
    document_type   VARCHAR(50)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    raw_content     TEXT,
    tenant_id       CHAR(36),
    agent_id        CHAR(36),
    tool_id         CHAR(36),
    api_id          CHAR(36),
    source_uri      VARCHAR(1000),
    error_message   VARCHAR(2000),
    chunk_count     INT NOT NULL DEFAULT 0,
    metadata        JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_kd_document_type ON knowledge_documents (document_type);
CREATE INDEX IF NOT EXISTS idx_kd_tenant_id ON knowledge_documents (tenant_id);
CREATE INDEX IF NOT EXISTS idx_kd_tool_id ON knowledge_documents (tool_id);
CREATE INDEX IF NOT EXISTS idx_kd_status ON knowledge_documents (status);

CREATE TABLE IF NOT EXISTS knowledge_chunks (
    id                   UUID PRIMARY KEY,
    document_id          UUID NOT NULL REFERENCES knowledge_documents(id) ON DELETE CASCADE,
    chunk_index          INT NOT NULL,
    content              TEXT NOT NULL,
    title                VARCHAR(500),
    document_type        VARCHAR(50) NOT NULL,
    tenant_id            CHAR(36),
    agent_id             CHAR(36),
    tool_id              CHAR(36),
    api_id               CHAR(36),
    embedding_model      VARCHAR(50),
    embedding_dimensions INT,
    embedding_json       TEXT,
    metadata             JSONB,
    content_tsv          tsvector GENERATED ALWAYS AS (to_tsvector('english', coalesce(content, ''))) STORED,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_kc_document_id ON knowledge_chunks (document_id);
CREATE INDEX IF NOT EXISTS idx_kc_document_type ON knowledge_chunks (document_type);
CREATE INDEX IF NOT EXISTS idx_kc_tool_id ON knowledge_chunks (tool_id);
CREATE INDEX IF NOT EXISTS idx_kc_tenant_id ON knowledge_chunks (tenant_id);
CREATE INDEX IF NOT EXISTS idx_kc_content_tsv ON knowledge_chunks USING GIN (content_tsv);
