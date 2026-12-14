-- DocsIA : schéma initial

CREATE EXTENSION IF NOT EXISTS vector;

create table technology (
    id uuid primary key default gen_random_uuid(),
    slug text not null unique,
    name text not null,
    description text,
    enabled boolean not null default true,
    created_at timestamptz not null default now()
);

create table doc_version (
    id uuid primary key default gen_random_uuid(),
    technology_id uuid not null references technology (id) on delete no action,
    version text not null,
    is_lts boolean not null default false,
    is_latest_stable boolean not null default false,
    status text not null default 'PENDING',
    docs_base_url text,
    released_at date,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint uq_doc_version unique (technology_id, version),
    constraint ck_doc_version_stable check (version ~ '^[0-9]+(\.[0-9]+){0,2}$'),
    constraint ck_doc_version_status check (status in ('PENDING', 'INGESTING', 'READY', 'DEGRADED', 'FAILED'))
);

create unique index uq_doc_version_latest_stable on doc_version (technology_id) where is_latest_stable;

create table doc_page (
    id uuid primary key default gen_random_uuid(),
    doc_version_id uuid not null references doc_version (id) on delete cascade,
    url text not null,
    title text,
    content_hash char(64) not null,
    chunk_count integer not null default 0,
    last_ingested_at timestamptz not null default now(),
    constraint uq_doc_page unique (doc_version_id, url)
);

create table ingestion_job (
    id uuid primary key default gen_random_uuid(),
    technology_id uuid references technology (id) on delete no action,
    doc_version_id uuid references doc_version (id) on delete set null,
    trigger_type text not null,
    status text not null,
    pages_total integer not null default 0,
    pages_ok integer not null default 0,
    pages_failed integer not null default 0,
    pages_skipped integer not null default 0,
    error_summary text,
    started_at timestamptz not null default now(),
    finished_at timestamptz,
    constraint ck_ingestion_job_trigger check (trigger_type in ('MANUAL', 'SCHEDULED')),
    constraint ck_ingestion_job_status check (status in ('RUNNING', 'SUCCEEDED', 'PARTIAL', 'FAILED'))
);

create unique index uq_ingestion_job_running_per_tech on ingestion_job (technology_id) where status = 'RUNNING';

create table conversation (
    id uuid primary key,
    technology_slug text,
    version text,
    summary text,
    created_at timestamptz not null default now(),
    last_activity_at timestamptz not null default now(),
    expires_at timestamptz not null
);

create index idx_conversation_expires_at on conversation (expires_at);

create table message (
    id uuid primary key default gen_random_uuid(),
    conversation_id uuid not null references conversation (id) on delete cascade,
    role text not null,
    content text not null,
    standalone_question text,
    sources jsonb,
    technology_slug text,
    version text,
    answered boolean,
    latency_ms integer,
    created_at timestamptz not null default now(),
    constraint ck_message_role check (role in ('USER', 'ASSISTANT'))
);

create index idx_message_conversation_created on message (conversation_id, created_at);

create table vector_store (
    id uuid primary key default gen_random_uuid(),
    content text,
    metadata jsonb,
    embedding vector(768)
);

create index idx_vector_store_embedding on vector_store using hnsw (embedding vector_cosine_ops);

create index idx_vector_store_metadata on vector_store using gin (metadata jsonb_path_ops);

create index idx_vector_store_doc_page on vector_store ((metadata ->> 'doc_page_id'));