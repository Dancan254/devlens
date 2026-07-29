create extension if not exists vector;
create extension if not exists hstore;

create table analysis_memory (
    id        uuid primary key,
    content   text,
    metadata  json,
    embedding vector(768)
);

create index idx_analysis_memory_embedding
    on analysis_memory using hnsw (embedding vector_cosine_ops);
