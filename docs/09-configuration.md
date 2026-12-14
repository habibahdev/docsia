# 09 — Configuration

## 1. Variables d'environnement

| Variable | Obligatoire | Défaut | Description |
|---|---|---|---|
| `GEMINI_API_KEY` | oui | — | Clé API Google Gemini (chat + embeddings) |
| `GEMINI_CHAT_MODEL` | non | `gemini-2.5-flash` | Modèle de génération (à choisir selon coût/latence) |
| `GEMINI_EMBEDDING_MODEL` | non | `gemini-embedding-001` | Modèle d'embedding ; dimension de sortie fixée à 768 |
| `DB_URL` | non | `jdbc:postgresql://localhost:5432/docsia` | URL JDBC |
| `DB_USER` | non | `docsia` | Utilisateur |
| `DB_PASSWORD` | oui (prod) | `docsia` en local | Mot de passe |
| `DOCSIA_ADMIN_KEY` | non | *(vide = admin désactivé)* | Clé de l'en-tête `X-Admin-Key` |
| `DOCSIA_CORS_ORIGINS` | oui (prod) | `http://localhost:4200` | Origines autorisées, séparées par des virgules |
| `DOCSIA_RATE_LIMIT_PER_MINUTE` | non | `20` | Requêtes de chat par minute et par IP |
| `DOCSIA_INGESTION_SCHEDULER` | non | `false` | Active l'ingestion planifiée (à mettre à `true` en production) |
| `SPRING_PROFILES_ACTIVE` | non | `dev` | `dev`, `test`, `prod` |

> À valider dans la documentation de **Spring AI 2.0.x** avant le premier démarrage : les noms exacts des propriétés `spring.ai.google.genai.*` (notamment `embedding.text.options.dimensions`), et la disponibilité des modèles `gemini-2.5-flash` / `gemini-embedding-001` côté Google (sinon, les remplacer via les variables ci-dessus).

## 2. Configuration Spring (`backend/src/main/resources/`)

### `application.yml`

```yaml
# Application
spring.application.name=docsia
spring.profiles.active=${SPRING_PROFILES_ACTIVE:dev}

  # Virtual Threads
spring.threads.virtual.enabled=true

  # Database
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/docsia}
spring.datasource.username=${DB_USER:docsia}
spring.datasource.password=${DB_PASSWORD:docsia}

  # JPA / Hibernate
spring.jpa.open-in-view=false
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.properties.hibernate.jdbc.time_zone=UTC

  # Flyway
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration

  # Google Gemini - Chat
spring.ai.google.genai.api-key=${GEMINI_API_KEY}
spring.ai.google.genai.chat.options.model=${GEMINI_CHAT_MODEL:gemini-2.5-flash}
spring.ai.google.genai.chat.options.temperature=0.2

  # Google Gemini - Embeddings
spring.ai.google.genai.embedding.api-key=${GEMINI_API_KEY}
spring.ai.google.genai.embedding.text.options.model=${GEMINI_EMBEDDING_MODEL:gemini-embedding-001}
spring.ai.google.genai.embedding.text.options.dimensions=768

  # PgVector
  # ADR-006 : les dimensions doivent rester égales à vector(768)
spring.ai.vectorstore.pgvector.initialize-schema=false
  # Schéma géré par Flyway
spring.ai.vectorstore.pgvector.index-type=HNSW
spring.ai.vectorstore.pgvector.distance-type=COSINE_DISTANCE
spring.ai.vectorstore.pgvector.dimensions=768
spring.ai.vectorstore.pgvector.table-name=vector_store

  # Server
server.port=8080
server.shutdown=graceful

  # Actuator
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.probes.enabled=true
management.endpoint.health.show-details=when-authorized

  # DocsIA - Administration
docsia.admin-key=${DOCSIA_ADMIN_KEY:}

  # DocsIA - CORS
docsia.cors.allowed-origins=${DOCSIA_CORS_ORIGINS:http://localhost:4200}

  # DocsIA - Rate Limiting
docsia.rate-limit.chat-per-minute=${DOCSIA_RATE_LIMIT_PER_MINUTE:20}

  # DocsIA - RAG
docsia.rag.top-k=8
docsia.rag.similarity-threshold=0.55
docsia.rag.temperature=0.2
docsia.rag.max-output-tokens=1500
docsia.rag.context-token-budget=6000

  # DocsIA - Conversation
docsia.conversation.window-size=10
docsia.conversation.summary-threshold=12
docsia.conversation.retention-days=30

  # DocsIA - Ingestion
docsia.ingestion.scheduler.enabled=${DOCSIA_INGESTION_SCHEDULER:false}
docsia.ingestion.scheduler.cron=0 0 3 * * *
docsia.ingestion.versions-window=4
docsia.ingestion.min-success-ratio=0.95

  # DocsIA - Ingestion HTTP
docsia.ingestion.http.user-agent=DocsIA-Ingestion/0.1 (+https://github.com/VOTRE-ORGANISATION/docsia)
docsia.ingestion.http.requests-per-second=2
docsia.ingestion.http.allowed-domains[0]=docs.spring.io
docsia.ingestion.http.allowed-domains[1]=docs.oracle.com
docsia.ingestion.http.allowed-domains[2]=dev.java
```

Cohérences à respecter :
- `dimensions` (embedding **et** pgvector) = `768` = `vector(768)` dans `V1__init.sql`.
- `min-success-ratio: 0.95` = `IngestionJob.DEFAULT_MIN_SUCCESS_RATIO`.
- `retention-days: 30` = durée de rétention des conversations ([03](03-modele-de-donnees.md) §7).

### Profils

`application-dev.yml`
```yaml
# Logging
logging.level.com.docsia=DEBUG
logging.level.org.springframework.ai=INFO
logging.level.org.flywaydb=INFO

  # DocsIA - Ingestion
docsia.ingestion.scheduler.enabled=false
```

`application-test.yml`
```yaml
# Base fournie par Testcontainers (@ServiceConnection) ; Gemini est simulé dans les tests.

# Google Gemini - Tests
spring.ai.google.genai.api-key=test-key
spring.ai.google.genai.embedding.api-key=test-key

  # DocsIA - Administration
docsia.admin-key=test-admin-key

  # DocsIA - Ingestion
docsia.ingestion.scheduler.enabled=false
```

`application-prod.yml`
```yaml
# JPA / Hibernate
spring.jpa.show-sql=false

  # Server - Reverse Proxy
  # IP cliente réelle derrière le reverse proxy (rate limiting)
server.forward-headers-strategy=native

  # Logging - Structured Logs (JSON)
logging.structured.format.console=ecs
logging.level.root=INFO
logging.level.com.docsia=INFO

  # Actuator
management.endpoint.health.show-details=never
```

## 3. Docker

### `docker-compose.yml` (racine)

Le service `frontend` est dans le profil `frontend` : `docker compose up` ne construit que `db` et `backend` tant que le projet Angular n'existe pas. Pour l'ensemble : `docker compose --profile frontend up --build`.

```yaml
services:
  db:
    image: pgvector/pgvector:pg17
    container_name: docsia-db
    environment:
      POSTGRES_DB: docsia
      POSTGRES_USER: ${DB_USER:-docsia}
      POSTGRES_PASSWORD: ${DB_PASSWORD:-docsia}
    volumes:
      - pgdata:/var/lib/postgresql/data
    ports:
      - "127.0.0.1:5432:5432"          # local uniquement ; à retirer en production
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USER:-docsia} -d docsia"]
      interval: 5s
      timeout: 3s
      retries: 10
    restart: unless-stopped

  backend:
    build: ./backend
    container_name: docsia-backend
    depends_on:
      db:
        condition: service_healthy
    environment:
      DB_URL: jdbc:postgresql://db:5432/docsia
      DB_USER: ${DB_USER:-docsia}
      DB_PASSWORD: ${DB_PASSWORD:-docsia}
      GEMINI_API_KEY: ${GEMINI_API_KEY:-}
      GEMINI_CHAT_MODEL: ${GEMINI_CHAT_MODEL:-gemini-2.5-flash}
      GEMINI_EMBEDDING_MODEL: ${GEMINI_EMBEDDING_MODEL:-gemini-embedding-001}
      DOCSIA_ADMIN_KEY: ${DOCSIA_ADMIN_KEY:-}
      DOCSIA_CORS_ORIGINS: ${DOCSIA_CORS_ORIGINS:-http://localhost:4200}
      DOCSIA_INGESTION_SCHEDULER: ${DOCSIA_INGESTION_SCHEDULER:-false}
      SPRING_PROFILES_ACTIVE: ${SPRING_PROFILES_ACTIVE:-dev}
    ports:
      - "8080:8080"
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8080/actuator/health/readiness"]
      interval: 15s
      timeout: 5s
      retries: 5
      start_period: 40s
    restart: unless-stopped

  frontend:
    profiles: ["frontend"]              # activé quand le projet Angular existera
    build: ./frontend
    container_name: docsia-frontend
    depends_on:
      - backend
    ports:
      - "4200:80"                       # Angular compilé, servi par Nginx
    restart: unless-stopped

volumes:
  pgdata:
```

### `backend/Dockerfile`

```dockerfile
# ---- Build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# ---- Runtime ----
FROM eclipse-temurin:21-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --no-create-home --shell /usr/sbin/nologin docsia
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
USER docsia
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
```

`curl` est installé dans l'image d'exécution uniquement pour le `healthcheck` du compose.

### `backend/.dockerignore`

```
target/
.git/
.idea/
.vscode/
*.iml
.env
```

## 4. Fichiers d'environnement et Git

### `.env.example` (versionné)

```dotenv
# Obligatoire
GEMINI_API_KEY=

# Modèles Gemini (optionnel : valeurs par défaut dans application.yml)
GEMINI_CHAT_MODEL=gemini-2.5-flash
GEMINI_EMBEDDING_MODEL=gemini-embedding-001

# Base de données
DB_USER=docsia
DB_PASSWORD=change-me

# Optionnel
DOCSIA_ADMIN_KEY=
DOCSIA_CORS_ORIGINS=http://localhost:4200
DOCSIA_INGESTION_SCHEDULER=false
SPRING_PROFILES_ACTIVE=dev
```

Le `.env` réel n'est **jamais** commité : le `.gitignore` racine ignore `.env` et `.env.*` (sauf `.env.example`), ainsi que `target/`, `node_modules/`, `frontend/dist/`, `frontend/.angular/`, les fichiers d'IDE et `docker-compose.override.yml`.

## 5. Dépendances du `pom.xml`

Spring Boot 4.1.3 (parent), Java 21, Spring AI 2.0.3 (BOM).

| Besoin | Dépendance | Statut |
|---|---|---|
| Web, validation, Actuator | `spring-boot-starter-webmvc`, `-validation`, `-actuator` | ✅ en place |
| Persistance | `spring-boot-starter-data-jpa`, pilote `postgresql` | ✅ en place |
| Migrations | `spring-boot-starter-flyway`, `flyway-database-postgresql` | ✅ en place |
| IA | `spring-ai-starter-model-google-genai`, `…-google-genai-embedding`, `spring-ai-starter-vector-store-pgvector` | ✅ en place |
| Parsing HTML | `jsoup` | ✅ en place |
| Tests | Starters de test, Testcontainers, `cucumber-bom` + `cucumber-java` + `cucumber-junit-platform-engine`, `junit-platform-suite`, `assertj-core` | ✅ en place |
| Format | `spotless-maven-plugin` (Google Java Format) | ✅ en place (lancé à la main et en CI) |
| Conversion HTML → Markdown | bibliothèque dédiée (ex. flexmark ou équivalent) | Phase 2 |
| Rate limiting | Bucket4j (ou filtre maison) | Phase 4 |
| OpenAPI | springdoc-openapi — **vérifier la compatibilité avec Spring Boot 4** | Phase 4 |
| Doubles HTTP pour tests | WireMock | Phase 3 |
| Scénarios d'intégration | `cucumber-spring` | Phase 3 |
| Métriques Prometheus | `micrometer-registry-prometheus` (puis exposer `prometheus` dans Actuator) | Phase 6 |
|Couverture | jacoco-maven-plugin | ✅ en place|
| Analyse qualité | SonarQube Cloud (propriétés sonar.* du pom, secret SONAR_TOKEN) | ✅ en place |

Points à contrôler au premier build :
- si `spring-boot-starter-flyway` ne résout pas, utiliser `org.flywaydb:flyway-core` ;
- si les artefacts Testcontainers ne résolvent pas, utiliser les noms de la génération 1.x (`junit-jupiter`, `postgresql`) ;
- si le moteur Cucumber n'est pas détecté avec la version de JUnit livrée par Spring Boot, passer `cucumber.version` à la dernière 7.x ;
- `jsoup`, `spotless` et `cucumber` : versions à remplacer par les dernières stables si Maven en signale.

## 6. Développement local

1. `cp .env.example .env` puis renseigner `GEMINI_API_KEY`.
2. `docker compose up -d db` : base seule (pgvector inclus).
3. Formater et tester :
   ```bash
   cd backend
   mvn spotless:apply     # obligatoire avant le premier commit (la CI exécute spotless:check)
   mvn test               # tests unitaires + scénarios Cucumber
   ```
4. Lancer le backend : `mvn spring-boot:run` (ou depuis l'IDE).
5. Vérifier schéma et santé :
   ```bash
   docker compose exec db psql -U docsia -d docsia -c "\dt"
   docker compose exec db psql -U docsia -d docsia -c "SELECT slug, name FROM technology;"
   docker compose exec db psql -U docsia -d docsia -c "SELECT version, success FROM flyway_schema_history;"
   curl http://localhost:8080/actuator/health
   ```
   Attendu : 8 tables (dont `flyway_schema_history`), 5 technologies, 2 migrations en succès, `{"status":"UP"}`.
6. Ingérer un petit corpus : `POST /api/v1/admin/ingestions` (avec `DOCSIA_ADMIN_KEY` défini) sur une seule version.
7. Frontend en développement : `npm install` puis `ng serve` dans `frontend/` (port 4200, proxy `/api` vers `http://localhost:8080`).
8. `docker compose --profile frontend up --build` pour valider l'ensemble avant une PR qui touche l'infrastructure.
