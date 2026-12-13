# 03 — Modèle de données

Base unique : **PostgreSQL + pgvector**. Le schéma est géré par **Flyway** ([ADR-010](11-decisions-techniques.md)) ; Hibernate est en `ddl-auto: validate` : toute divergence entre entités et schéma fait échouer le démarrage.

| Migration | Contenu |
|---|---|
| `V1__init.sql` | Extension `vector`, toutes les tables, contraintes et index |
| `V2__seed_technologies.sql` | Technologies de la phase 1 (les versions sont créées par l'ingestion) |

Emplacement : `backend/src/main/resources/db/migration/`. Une migration appliquée n'est **jamais modifiée** : toute correction passe par une nouvelle migration (`V3__…`).

## 1. Schéma conceptuel

```mermaid
erDiagram
    TECHNOLOGY ||--o{ DOC_VERSION : "possède"
    DOC_VERSION ||--o{ DOC_PAGE : "contient"
    DOC_PAGE ||--o{ VECTOR_STORE : "est découpée en"
    TECHNOLOGY ||--o{ INGESTION_JOB : "déclenche"
    DOC_VERSION ||--o{ INGESTION_JOB : "cible"
    CONVERSATION ||--o{ MESSAGE : "contient"

    TECHNOLOGY {
        uuid id PK
        text slug UK
        text name
        boolean enabled
    }
    DOC_VERSION {
        uuid id PK
        uuid technology_id FK
        text version
        boolean is_lts
        boolean is_latest_stable
        text status
    }
    DOC_PAGE {
        uuid id PK
        uuid doc_version_id FK
        text url
        char content_hash
        int chunk_count
    }
    VECTOR_STORE {
        uuid id PK
        text content
        jsonb metadata
        vector embedding
    }
    INGESTION_JOB {
        uuid id PK
        text trigger_type
        text status
        int pages_ok
        int pages_failed
    }
    CONVERSATION {
        uuid id PK
        text technology_slug
        text version
        text summary
        timestamptz expires_at
    }
    MESSAGE {
        uuid id PK
        uuid conversation_id FK
        text role
        text content
        jsonb sources
    }
```

> `VECTOR_STORE` est la table du `PgVectorStore` de Spring AI. Le lien avec `DOC_PAGE` est porté par la métadonnée `doc_page_id` (pas de clé étrangère SQL) ; il n'existe **pas d'entité JPA** pour cette table.

## 2. Tables

### `technology`
| Colonne | Type | Notes |
|---|---|---|
| `id` | `uuid` PK | |
| `slug` | `text` UNIQUE | `java-se`, `spring-framework`, `spring-boot`, `spring-data-jpa`, `spring-security` |
| `name` | `text` | Libellé affiché |
| `description` | `text` | |
| `enabled` | `boolean` | Désactiver sans supprimer |
| `created_at` | `timestamptz` | |

### `doc_version`
| Colonne | Type | Notes |
|---|---|---|
| `id` | `uuid` PK | |
| `technology_id` | `uuid` FK | |
| `version` | `text` | Version documentaire : `21`, `4.1`, `4.1.3` |
| `is_lts` | `boolean` | Pertinent surtout pour Java |
| `is_latest_stable` | `boolean` | Un seul `true` par technologie (index unique partiel) |
| `status` | `text` | `PENDING`, `INGESTING`, `READY`, `DEGRADED`, `FAILED` |
| `docs_base_url` | `text` | |
| `released_at` | `date` | Si connue |
| `created_at`, `updated_at` | `timestamptz` | |

Contraintes :
- `UNIQUE (technology_id, version)`.
- `CHECK (version ~ '^[0-9]+(\.[0-9]+){0,2}$')` : **règle positive** — seules les versions numériques pointées sont acceptées ; `-RC1`, `-M2`, `-SNAPSHOT`, `-ea`, `4.1.x`, etc. sont rejetés sans liste noire à maintenir.
- `CHECK (status IN (…))`.
- Index unique partiel `uq_doc_version_latest_stable` sur `(technology_id) WHERE is_latest_stable`.

### `doc_page`
| Colonne | Type | Notes |
|---|---|---|
| `id` | `uuid` PK | |
| `doc_version_id` | `uuid` FK | `ON DELETE CASCADE` |
| `url` | `text` | URL canonique de la page source |
| `title` | `text` | |
| `content_hash` | `char(64)` | SHA-256 du contenu nettoyé (ingestion incrémentale) |
| `chunk_count` | `int` | |
| `last_ingested_at` | `timestamptz` | |

Contrainte : `UNIQUE (doc_version_id, url)`.

### `ingestion_job`
| Colonne | Type | Notes |
|---|---|---|
| `id` | `uuid` PK | |
| `technology_id` | `uuid` FK nullable | |
| `doc_version_id` | `uuid` FK nullable | `ON DELETE SET NULL` : l'historique des jobs survit à la suppression d'une version |
| `trigger_type` | `text` | `MANUAL`, `SCHEDULED` (contrainte `CHECK`) |
| `status` | `text` | `RUNNING`, `SUCCEEDED`, `PARTIAL`, `FAILED` (contrainte `CHECK`) |
| `pages_total`, `pages_ok`, `pages_failed`, `pages_skipped` | `int` | |
| `error_summary` | `text` | |
| `started_at`, `finished_at` | `timestamptz` | |

Index unique partiel `uq_ingestion_job_running_per_tech` sur `(technology_id) WHERE status = 'RUNNING'` : **un seul job actif par technologie**, ce qui permet de répondre `409` proprement.

### `conversation`
| Colonne | Type | Notes |
|---|---|---|
| `id` | `uuid` PK | UUID v4 généré **par l'application** (pas de valeur par défaut SQL) ; sert de jeton d'accès ([12](12-securite-et-confidentialite.md)) |
| `technology_slug` | `text` nullable | Choix courant, null = Auto |
| `version` | `text` nullable | Choix courant |
| `summary` | `text` | Résumé glissant des anciens échanges |
| `created_at`, `last_activity_at` | `timestamptz` | |
| `expires_at` | `timestamptz` | Renouvelé à chaque activité ; index `idx_conversation_expires_at` |

### `message`
| Colonne | Type | Notes |
|---|---|---|
| `id` | `uuid` PK | |
| `conversation_id` | `uuid` FK | `ON DELETE CASCADE` |
| `role` | `text` | `USER`, `ASSISTANT` (contrainte `CHECK`) |
| `content` | `text` | |
| `standalone_question` | `text` | Question reformulée (messages `USER`) |
| `sources` | `jsonb` | Sources citées (messages `ASSISTANT`) |
| `technology_slug`, `version` | `text` | Portée effective utilisée pour la réponse |
| `answered` | `boolean` | `false` si « non trouvé » |
| `latency_ms` | `int` | |
| `created_at` | `timestamptz` | Index `(conversation_id, created_at)` |

### `vector_store` (Spring AI)
| Colonne | Type | Notes |
|---|---|---|
| `id` | `uuid` PK | |
| `content` | `text` | Texte de l'extrait (avec fil d'Ariane) |
| `metadata` | `jsonb` | Voir ci-dessous |
| `embedding` | `vector(768)` | Dimension figée ([ADR-006](11-decisions-techniques.md)) ; doit égaler `spring.ai.vectorstore.pgvector.dimensions` |

Métadonnées d'un extrait :

| Clé | Exemple |
|---|---|
| `technology` | `spring-boot` |
| `version` | `4.1` |
| `doc_page_id` | UUID de la page |
| `url` | URL de la page source (avec ancre si possible) |
| `title` | Titre de la page |
| `section_path` | `Core Features > Externalized Configuration` |
| `chunk_index` | `3` |
| `has_code` | `true` |

Index :
- **HNSW** sur `embedding` (`vector_cosine_ops`) ;
- **GIN `jsonb_path_ops`** sur `metadata` : Spring AI traduit les filtres (`technology == … && version == …`) en jsonpath, qu'un index btree sur expression n'accélère pas ;
- btree sur `(metadata ->> 'doc_page_id')` pour supprimer/remplacer les extraits d'une page lors de la ré-ingestion.

## 3. Correspondance entités JPA

| Entité | Package | Table | Particularités de mapping |
|---|---|---|---|
| `Technology` | `version` | `technology` | Identifiant généré (`GenerationType.UUID`) |
| `DocVersion` | `version` | `doc_version` | Refuse toute version non stable dès le constructeur ; `status` en `EnumType.STRING` |
| `DocPage` | `ingestion` | `doc_page` | `content_hash` mappé en `SqlTypes.CHAR` (longueur 64) |
| `IngestionJob` | `ingestion` | `ingestion_job` | Calcule statut du job et statut résultant de la version |
| `Conversation` | `conversation` | `conversation` | Identifiant assigné par l'application (`UUID.randomUUID()`) |
| `Message` | `conversation` | `message` | `sources` en `String` + `@JdbcTypeCode(SqlTypes.JSON)` (`jsonb`) ; sérialisation faite par la couche service |

Conventions communes : constructeur sans argument `protected`, constructeurs/fabriques métier publics, temps passé en paramètre (`Instant now`) pour rester testable, associations `LAZY`, `equals/hashCode` fondés sur l'identifiant, enums en `STRING`, dates en `Instant` (`timestamptz`) ou `LocalDate` (`date`).

Si la validation Hibernate signale un écart sur `content_hash` (`bpchar` contre `varchar`), la correction est une migration `V3__content_hash_varchar.sql` (`ALTER TABLE doc_page ALTER COLUMN content_hash TYPE varchar(64);`) et le retrait de `@JdbcTypeCode(SqlTypes.CHAR)`.

## 4. Règles d'intégrité et où elles sont appliquées

| Règle | Domaine (Java) | Base (SQL) | API |
|---|---|---|---|
| Version stable uniquement | `VersionPolicy`, constructeur de `DocVersion` | `ck_doc_version_stable` | `422 version-not-available` |
| Une seule « dernière stable » par technologie | — | `uq_doc_version_latest_stable` | — |
| Version sans technologie interdite | `VersionPolicy.requireTechnologyWhenVersionGiven` | — | `422 version-requires-technology` |
| Seules les versions `READY` sont proposées | `VersionCatalog` | — | `422 version-not-available` |
| Un seul job actif par technologie | — | `uq_ingestion_job_running_per_tech` | `409 ingestion-already-running` |
| Statut de version après ingestion (seuil 95 %) | `IngestionJob.resultingVersionStatus` | — | — |
| Rôle de message valide | `MessageRole` | `ck_message_role` | — |
| Expiration des conversations | `Conversation.isExpiredAt` | `expires_at` + purge | `404 conversation-not-found` |

Ces règles métier sont vérifiées par les scénarios Cucumber ([07](07-strategie-de-tests.md)).

**Changer la « dernière stable »** (dans une seule transaction) :
1. `DocVersionRepository.clearLatestStable(technologyId, now)` ;
2. `flush()` — l'index unique partiel n'autorise qu'une ligne `true` à la fois ;
3. `markLatestStable(true, now)` sur la nouvelle version.

## 5. Scripts SQL

### `V1__init.sql`

```sql
-- DocsIA : schéma initial
-- Nécessite PostgreSQL 13+ (gen_random_uuid() natif) et l'extension pgvector.

CREATE EXTENSION IF NOT EXISTS vector;

-- ---------------------------------------------------------------------------
-- Technologies et versions de documentation
-- ---------------------------------------------------------------------------
CREATE TABLE technology (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    slug        text        NOT NULL UNIQUE,
    name        text        NOT NULL,
    description text,
    enabled     boolean     NOT NULL DEFAULT true,
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE doc_version (
    id               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    technology_id    uuid        NOT NULL REFERENCES technology (id),
    version          text        NOT NULL,
    is_lts           boolean     NOT NULL DEFAULT false,
    is_latest_stable boolean     NOT NULL DEFAULT false,
    status           text        NOT NULL DEFAULT 'PENDING',
    docs_base_url    text,
    released_at      date,
    created_at       timestamptz NOT NULL DEFAULT now(),
    updated_at       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_doc_version UNIQUE (technology_id, version),
    -- Versions stables uniquement : numérique pointé (21, 4.1, 4.1.3). Rejette -RC1, -M2, -SNAPSHOT, -ea…
    CONSTRAINT ck_doc_version_stable CHECK (version ~ '^[0-9]+(\.[0-9]+){0,2}$'),
    CONSTRAINT ck_doc_version_status CHECK (status IN ('PENDING', 'INGESTING', 'READY', 'DEGRADED', 'FAILED'))
);

-- Une seule « dernière stable » par technologie
CREATE UNIQUE INDEX uq_doc_version_latest_stable
    ON doc_version (technology_id) WHERE is_latest_stable;

CREATE TABLE doc_page (
    id               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    doc_version_id   uuid        NOT NULL REFERENCES doc_version (id) ON DELETE CASCADE,
    url              text        NOT NULL,
    title            text,
    content_hash     char(64)    NOT NULL,
    chunk_count      integer     NOT NULL DEFAULT 0,
    last_ingested_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_doc_page UNIQUE (doc_version_id, url)
);

-- ---------------------------------------------------------------------------
-- Jobs d'ingestion
-- ---------------------------------------------------------------------------
CREATE TABLE ingestion_job (
    id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    technology_id  uuid REFERENCES technology (id),
    doc_version_id uuid REFERENCES doc_version (id) ON DELETE SET NULL,
    trigger_type   text        NOT NULL,
    status         text        NOT NULL,
    pages_total    integer     NOT NULL DEFAULT 0,
    pages_ok       integer     NOT NULL DEFAULT 0,
    pages_failed   integer     NOT NULL DEFAULT 0,
    pages_skipped  integer     NOT NULL DEFAULT 0,
    error_summary  text,
    started_at     timestamptz NOT NULL DEFAULT now(),
    finished_at    timestamptz,
    CONSTRAINT ck_ingestion_job_trigger CHECK (trigger_type IN ('MANUAL', 'SCHEDULED')),
    CONSTRAINT ck_ingestion_job_status  CHECK (status IN ('RUNNING', 'SUCCEEDED', 'PARTIAL', 'FAILED'))
);

-- Un seul job actif par technologie (permet de répondre 409 proprement)
CREATE UNIQUE INDEX uq_ingestion_job_running_per_tech
    ON ingestion_job (technology_id) WHERE status = 'RUNNING';

-- ---------------------------------------------------------------------------
-- Conversations anonymes
-- ---------------------------------------------------------------------------
CREATE TABLE conversation (
    id               uuid PRIMARY KEY,                 -- UUID v4 généré par l'application
    technology_slug  text,
    version          text,
    summary          text,
    created_at       timestamptz NOT NULL DEFAULT now(),
    last_activity_at timestamptz NOT NULL DEFAULT now(),
    expires_at       timestamptz NOT NULL
);
CREATE INDEX idx_conversation_expires_at ON conversation (expires_at);

CREATE TABLE message (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id     uuid        NOT NULL REFERENCES conversation (id) ON DELETE CASCADE,
    role                text        NOT NULL,
    content             text        NOT NULL,
    standalone_question text,
    sources             jsonb,
    technology_slug     text,
    version             text,
    answered            boolean,
    latency_ms          integer,
    created_at          timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_message_role CHECK (role IN ('USER', 'ASSISTANT'))
);
CREATE INDEX idx_message_conversation_created ON message (conversation_id, created_at);

-- ---------------------------------------------------------------------------
-- Table du VectorStore Spring AI (initialize-schema=false : gérée ici)
-- Dimension 768 : doit correspondre à spring.ai.vectorstore.pgvector.dimensions (ADR-006)
-- ---------------------------------------------------------------------------
CREATE TABLE vector_store (
    id        uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    content   text,
    metadata  jsonb,
    embedding vector(768)
);

CREATE INDEX idx_vector_store_embedding
    ON vector_store USING hnsw (embedding vector_cosine_ops);

-- Filtres jsonpath utilisés par Spring AI (technology, version…)
CREATE INDEX idx_vector_store_metadata
    ON vector_store USING gin (metadata jsonb_path_ops);

-- Suppression/remplacement des extraits d'une page lors de la ré-ingestion
CREATE INDEX idx_vector_store_doc_page
    ON vector_store ((metadata ->> 'doc_page_id'));
```

### `V2__seed_technologies.sql`

```sql
-- Technologies de la phase 1 (les versions sont créées par l'ingestion)
INSERT INTO technology (slug, name, description) VALUES
    ('java-se', 'Java SE', 'Plateforme Java Standard Edition : langage, bibliothèque standard, JVM'),
    ('spring-framework', 'Spring Framework', 'Conteneur IoC, injection de dépendances, AOP, accès aux données, Web'),
    ('spring-boot', 'Spring Boot', 'Configuration automatique, starters, Actuator, packaging'),
    ('spring-data-jpa', 'Spring Data JPA', 'Repositories, requêtes dérivées, intégration JPA/Hibernate'),
    ('spring-security', 'Spring Security', 'Authentification, autorisation, protection contre les attaques courantes')
ON CONFLICT (slug) DO NOTHING;
```

## 6. Points d'attention pgvector

- **Limite de dimensions** : un index HNSW sur le type `vector` est limité à 2000 dimensions. Le modèle d'embedding Gemini produit par défaut davantage ; on réduit donc la dimension de sortie (768) et on la **fige** : changer de dimension impose une migration de la colonne **et** une ré-ingestion complète.
- **Filtrage + HNSW** : un filtre sur les métadonnées appliqué après la recherche approximative peut renvoyer moins de résultats que `top-K`. Vérifier les parcours itératifs (*iterative scans*) de la version de pgvector de l'image Docker, ou partitionner par technologie si nécessaire. À mesurer avec le jeu d'évaluation ([06](06-rag-et-prompts.md)).
- **Distance** : cosinus (`vector_cosine_ops`), cohérent avec `distance-type: COSINE_DISTANCE` côté Spring AI.
- **Version de l'image** : `pgvector/pgvector:pg17` (version majeure de PostgreSQL figée).

## 7. Rétention et nettoyage

| Donnée | Règle |
|---|---|
| Conversations | Expirent après **30 jours** d'inactivité (`expires_at`) ; une conversation expirée est traitée comme inexistante (`findByIdAndExpiresAtAfter`) ; purge planifiée quotidienne (`deleteExpired`) ; messages supprimés en cascade |
| Conversations supprimées par le visiteur | Suppression immédiate |
| Extraits d'une page modifiée | Supprimés puis recréés lors de la ré-ingestion |
| Versions retirées de la fenêtre | Statut désactivé, extraits purgés par tâche d'administration |
| `ingestion_job` | Conservés 90 jours ; au démarrage, les jobs restés `RUNNING` sont repris ou marqués `FAILED` |
