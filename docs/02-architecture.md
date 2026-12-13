# 02 — Architecture

## 1. Vue d'ensemble

DocsIA suit une architecture **RAG** (Retrieval-Augmented Generation) en monolithe modulaire :

1. La documentation officielle est **ingérée** : nettoyée, découpée en extraits (chunks), vectorisée, stockée dans PostgreSQL/pgvector avec ses métadonnées (technologie, version, URL).
2. À chaque question, le backend **retrouve** les extraits les plus proches (filtrés par technologie et version), puis demande à Gemini de **rédiger** la réponse en s'appuyant uniquement sur ces extraits.
3. La conversation est persistée pour permettre les questions complémentaires.

```mermaid
flowchart TB
    subgraph Client
        FE[Frontend<br/>chat]
    end

    subgraph Backend["Backend Spring Boot (monolithe modulaire)"]
        API[API REST + SSE<br/>chat, conversations, technologies, admin]
        CONV[Conversation<br/>historique, résumé, paramètres]
        RAG[RAG<br/>reformulation, recherche, prompt, génération]
        VER[Versions<br/>résolution dernière stable]
        ING[Ingestion<br/>adaptateurs de sources, nettoyage, chunking, embeddings]
    end

    DB[(PostgreSQL<br/>+ pgvector)]
    GEM[Gemini API<br/>chat + embeddings]
    SRC[Documentation officielle<br/>Java / Spring]

    FE -->|HTTPS| API
    API --> CONV
    API --> RAG
    API --> VER
    API -->|admin| ING
    RAG --> CONV
    RAG --> VER
    RAG --> DB
    RAG --> GEM
    CONV --> DB
    VER --> DB
    ING --> SRC
    ING --> GEM
    ING --> DB
```

## 2. Flux d'une question

```mermaid
sequenceDiagram
    actor V as Visiteur
    participant FE as Frontend
    participant API as API
    participant C as Conversation
    participant R as RAG
    participant DB as PostgreSQL/pgvector
    participant G as Gemini

    V->>FE: « Et avec Spring Boot ? »
    FE->>API: POST /api/v1/chat/stream (conversationId, question, tech?, version?)
    API->>C: charger historique + paramètres
    C-->>API: derniers messages, résumé, tech/version
    API->>R: répondre(question, contexte)
    R->>G: reformuler en question autonome (si historique)
    G-->>R: « L'injection de dépendances avec Spring Boot ? »
    R->>DB: recherche vectorielle (filtre tech/version, top-K, seuil)
    DB-->>R: extraits + métadonnées
    alt aucun extrait au-dessus du seuil
        R-->>API: réponse « non trouvé » (sans appel LLM)
    else extraits pertinents
        R->>G: prompt (consignes + extraits + historique + question)
        G-->>R: flux de jetons
        R-->>API: flux de jetons + sources
    end
    API->>C: enregistrer question et réponse
    API-->>FE: événements SSE (meta, token…, sources, done)
```

## 3. Modules et packages Java

Package racine : `com.docsia`. Découpage **par domaine**, chaque domaine ayant ses couches internes.

```
com.docsia
├── DocsiaApplication.java
├── chat/              # Contrôleurs chat (REST + SSE), DTO de requête/réponse
├── conversation/      # Entités Conversation/Message, repository, service, mémoire, résumé
├── rag/               # RagService, QueryRewriter, PromptBuilder, RetrievalService, SourceMapper
├── ai/                # Abstractions (ChatGateway, EmbeddingGateway) + implémentation Gemini
├── ingestion/         # IngestionService, jobs, scheduler
│   ├── source/        # SourceAdapter + adaptateurs (JavaSe, SpringBoot, SpringFramework…)
│   ├── fetch/         # HTTP client poli (robots.txt, throttling, retries)
│   ├── clean/         # Extraction du contenu principal, conversion Markdown
│   └── chunk/         # Découpage par sections, blocs de code insécables
├── version/           # Technology, DocVersion, résolution « dernière stable », filtre sémantique
├── admin/             # Endpoints d'administration (clé d'API)
├── config/            # Configuration Spring (AI, CORS, rate limit, async, jobs)
└── common/            # Exceptions, ProblemDetail, utilitaires, horloge
```

Règles de dépendance :
- `chat` → `rag`, `conversation`, `version`
- `rag` → `ai`, `conversation`, `version`, `VectorStore`
- `ingestion` → `ai`, `version`, `VectorStore`
- `common` ne dépend de personne ; aucun cycle entre domaines.
- Les contrôleurs n'exposent jamais d'entités JPA : uniquement des DTO (records Java).

## 4. Composants clés

| Composant | Rôle | Remarques |
|---|---|---|
| `RagService` | Orchestre : reformulation → recherche → prompt → génération → sources | Orchestration **explicite** plutôt que des advisors seuls (voir [ADR-005](11-decisions-techniques.md)) |
| `QueryRewriter` | Transforme une question de suivi en question autonome | Appel LLM uniquement s'il y a un historique |
| `RetrievalService` | `VectorStore.similaritySearch` avec filtre métadonnées, top-K, seuil | Construit le filtre depuis `version/` |
| `PromptBuilder` | Assemble consignes, extraits numérotés `[S1]…`, historique, question | Prompts versionnés en ressources ([06](06-rag-et-prompts.md)) |
| `ChatGateway` / `EmbeddingGateway` | Abstraction du fournisseur IA | Implémentation Gemini via Spring AI |
| `ConversationService` | Création, historique, fenêtre glissante, résumé, expiration | Identifiant = UUID v4 |
| `VersionResolver` | « Dernière stable » par technologie, validation d'une version demandée | Filtre sur versions `READY` uniquement |
| `IngestionService` | Pipeline d'ingestion idempotent | Détail dans [05](05-ingestion-documentation.md) |
| `SourceAdapter` | Un adaptateur par technologie : découverte des versions et des pages | Point d'extension principal |

## 5. Résolution technologie / version

- **Technologie choisie + version choisie** : filtre `technology == X && version == V`.
- **Technologie choisie, version absente** : version = dernière stable `READY` de X.
- **Mode Auto** (aucune technologie) : filtre = union des couples *(technologie, dernière stable)* de toutes les technologies activées.
- **Version inexistante ou non stable** : erreur `422` avec la liste des versions disponibles.
- Les paramètres retenus sont enregistrés sur la conversation : le visiteur n'a pas à les répéter.

## 6. Streaming

- Le backend renvoie un flux `text/event-stream` (SSE). Spring MVC accepte un `Flux<ServerSentEvent<…>>` (Reactor est déjà tiré par Spring AI).
- Le frontend consomme la réponse via `fetch` + lecture du flux, car `EventSource` ne supporte que `GET` ([ADR-007](11-decisions-techniques.md)).
- Les **threads virtuels** Java 21 sont activés (`spring.threads.virtual.enabled=true`) pour les appels bloquants (JDBC, HTTP).

## 7. Déploiement cible

```mermaid
flowchart LR
    Internet --> RP[Reverse proxy<br/>TLS]
    RP --> FE[frontend]
    RP --> BE[backend :8080]
    BE --> DB[(postgres + pgvector<br/>volume persistant)]
    BE -->|HTTPS sortant| GEM[Gemini API]
    BE -->|HTTPS sortant| SRC[Docs officielles]
```

Trois conteneurs via Docker Compose (`db`, `backend`, `frontend`). Détails : [08](08-ci-cd-et-deploiement.md) et [09](09-configuration.md).

## 8. Principes transverses

- **Zéro état en mémoire applicative** pour la conversation : tout est en base (redémarrage sans perte, scalabilité horizontale possible).
- **Idempotence** de l'ingestion : rejouer un job ne duplique rien.
- **Dégradation propre** : erreur Gemini → réponse d'erreur explicite (`503`), jamais de trace technique côté client.
- **Observabilité** : identifiant de corrélation par requête, métriques Micrometer (durée de recherche, durée LLM, taux de « non trouvé », échecs d'ingestion).
- **Configuration externalisée** : aucune valeur sensible dans le dépôt.