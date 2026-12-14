# 11 — Décisions techniques (ADR)

Format : **Contexte → Décision → Conséquences**. Statuts : ✅ acceptée, 🟡 ouverte.
Une décision remplacée n'est pas supprimée : on ajoute une nouvelle ADR qui la remplace.

| ADR | Sujet | Statut |
|---|---|---|
| 001 | RAG plutôt que fine-tuning | ✅ |
| 002 | PostgreSQL + pgvector | ✅ |
| 003 | Gemini via Spring AI, derrière une abstraction | ✅ |
| 004 | Conversations anonymes par UUID | ✅ |
| 005 | Orchestration RAG explicite | ✅ |
| 006 | Embeddings en 768 dimensions | ✅ |
| 007 | Streaming SSE via `POST` + `fetch` | ✅ |
| 008 | Adaptateurs de sources par technologie | ✅ |
| 009 | Versions stables uniquement + fenêtre de versions | ✅ |
| 010 | Migrations Flyway | ✅ |
| 011 | Framework frontend : Angular | ✅ |
| 012 | Rate limiting en mémoire | ✅ |
| 013 | Administration par clé d'API | ✅ |
| 014 | Hébergement | 🟡 |
| 015 | Monolithe modulaire | ✅ |
| 016 | Analyse qualité : SonarQube Cloud | ✅ |

---

### ADR-001 — RAG plutôt que fine-tuning
- **Contexte** : les réponses doivent venir de la documentation officielle, sourcées, et suivre des versions qui changent souvent.
- **Décision** : architecture RAG (recherche d'extraits + génération contrainte).
- **Conséquences** : sources citables, mise à jour par simple ré-ingestion, pas d'entraînement. En contrepartie, la qualité dépend de l'ingestion et du découpage.

### ADR-002 — PostgreSQL + pgvector
- **Contexte** : choix initial ouvert entre PostgreSQL, MySQL, MongoDB. Besoin de recherche vectorielle, de données relationnelles (versions, conversations) et de filtrage par métadonnées. Le `pom.xml` contient déjà le starter pgvector et le pilote PostgreSQL.
- **Décision** : une seule base **PostgreSQL avec pgvector** pour vecteurs, métadonnées, versions et conversations.
- **Conséquences** : une seule technologie à exploiter ; transactions entre extraits et métadonnées ; intégration native Spring AI. Limites pgvector à surveiller ([03](03-modele-de-donnees.md) §4). MySQL et MongoDB écartés.

### ADR-003 — Gemini via Spring AI, derrière une abstraction
- **Contexte** : Gemini est le fournisseur choisi pour l'instant ; d'autres pourraient être testés.
- **Décision** : utiliser Spring AI (starters Google GenAI chat + embedding) mais exposer au reste du code des interfaces `ChatGateway` / `EmbeddingGateway`.
- **Conséquences** : changement de fournisseur localisé dans le package `ai/` ; tests simplifiés avec des faux. Un changement de modèle d'embedding impose une ré-ingestion complète.

### ADR-004 — Conversations anonymes par UUID
- **Contexte** : aucun compte utilisateur, mais le contexte de conversation est impératif.
- **Décision** : le serveur génère un UUID v4 (122 bits aléatoires) ; le client le conserve (stockage local) et le renvoie. L'identifiant fait office de jeton d'accès à la conversation.
- **Conséquences** : pas d'authentification à gérer. Qui connaît l'UUID accède à la conversation → ne jamais le journaliser en clair dans des lieux publics ni l'exposer dans des URL partageables. Perte du stockage local = perte d'accès à l'historique (acceptable). Expiration à 30 jours d'inactivité.

### ADR-005 — Orchestration RAG explicite
- **Contexte** : Spring AI propose des *advisors* de RAG et de mémoire prêts à l'emploi.
- **Décision** : écrire un `RagService` explicite (reformulation, recherche filtrée, seuil, prompt, génération, sources), en réutilisant les briques Spring AI (`ChatClient`, `VectorStore`, `EmbeddingModel`) mais pas la chaîne d'advisors.
- **Conséquences** : contrôle complet du filtre version, du seuil « non trouvé » sans appel LLM, de la liste des sources et du budget de contexte ; plus de code à tester. Réévaluable si les advisors couvrent ces besoins.

### ADR-006 — Embeddings en 768 dimensions
- **Contexte** : l'index HNSW de pgvector sur `vector` est limité à 2000 dimensions ; les embeddings Gemini sont par défaut plus grands mais acceptent une dimension de sortie réduite.
- **Décision** : dimension de sortie **768**, colonne `vector(768)`.
- **Conséquences** : index HNSW possible, stockage et latence réduits, légère perte de précision acceptée. Changer de dimension ou de modèle = ré-ingestion complète ; la valeur est donc figée dans la configuration et dans la migration. À confirmer par mesure sur le golden set avant la première grosse ingestion.

### ADR-007 — Streaming SSE via `POST` + `fetch`
- **Contexte** : la question doit être envoyée en corps JSON (conversation, version) ; `EventSource` ne gère que `GET`.
- **Décision** : `POST /api/v1/chat/stream` renvoyant `text/event-stream`, consommé par `fetch` + lecture du flux.
- **Conséquences** : pas de question dans l'URL (donc pas dans les logs d'accès) ; le frontend gère lui-même l'analyse des événements et l'annulation.

### ADR-008 — Adaptateurs de sources par technologie
- **Contexte** : chaque site officiel a sa structure, ses URL et ses versions.
- **Décision** : interface `SourceAdapter` (découverte des versions et des pages, extraction), une implémentation par technologie ; pipeline commun.
- **Conséquences** : ajouter une technologie ne touche pas au moteur RAG (ENF-11) ; chaque adaptateur doit être testé avec des pages de référence.

### ADR-009 — Versions stables uniquement + fenêtre de versions
- **Contexte** : exigence « pas de versions en développement » ; volume potentiellement important.
- **Décision** : rejeter tout qualificatif non stable à trois niveaux (adaptateur, SQL, API) ; ne conserver qu'une fenêtre configurable de versions récentes (+ LTS pour Java).
- **Conséquences** : coût et stockage maîtrisés ; certaines anciennes versions ne sont pas disponibles tant que la fenêtre ne les inclut pas (paramétrable).

### ADR-010 — Migrations Flyway
- **Décision** : Flyway pour tout le schéma, y compris `vector_store` (`initialize-schema: false`), Hibernate en `validate`.
- **Conséquences** : schéma reproductible en local, CI et production ; dépendances `flyway-core` et `flyway-database-postgresql` à ajouter.

### ADR-011 — Framework frontend : Angular
- **Contexte** : le dossier `frontend/` existait sans technologie décidée.
- **Décision** : **Angular** (TypeScript strict, composants *standalone*, signaux), dans `frontend/`.
- **Conséquences** :
  - Le flux SSE est lu avec `fetch` + `ReadableStream` (le `HttpClient` d'Angular n'est pas adapté à la lecture incrémentale d'un `POST` en flux), encapsulé dans un service qui expose un `Observable`/signal de jetons, avec annulation (`AbortController`).
  - Le rendu Markdown passe par une bibliothèque de conversion + coloration syntaxique ; le HTML produit est assaini (Angular assainit par défaut ; ne jamais contourner avec `bypassSecurityTrust*`).
  - L'`identifiant de conversation` est conservé dans `localStorage`.
  - Les contrats d'API ne dépendent pas de ce choix.

### ADR-012 — Rate limiting en mémoire
- **Contexte** : pas de compte, donc la limitation se fait par IP pour protéger le quota/coût Gemini.
- **Décision** : filtre avec compteurs en mémoire (type Bucket4j), configurable.
- **Conséquences** : simple pour une instance unique ; à remplacer par un stockage partagé (Redis, base) si plusieurs instances. Derrière un reverse proxy : lire l'IP cliente depuis un en-tête de confiance configuré.

### ADR-013 — Administration par clé d'API
- **Contexte** : pas de comptes, mais l'ingestion ne doit pas être publique.
- **Décision** : en-tête `X-Admin-Key` comparé à `DOCSIA_ADMIN_KEY` (comparaison à temps constant) ; routes désactivées si la clé n'est pas définie.
- **Conséquences** : suffisant pour un usage interne ; ne pas exposer `/admin` publiquement (règle du reverse proxy) ; remplaçable plus tard par une vraie authentification.

### ADR-014 — Hébergement 🟡
- **Options** : VPS + Docker Compose + reverse proxy ; plateforme PaaS à conteneurs.
- **Critères** : coût, volume persistant PostgreSQL avec pgvector, sorties HTTPS, simplicité de déploiement.
- **À décider avant** la phase 7.

### ADR-015 — Monolithe modulaire
- **Contexte** : petit projet, un seul déploiement, domaines liés.
- **Décision** : un backend unique découpé en packages par domaine.
- **Conséquences** : simplicité d'exploitation et de test ; frontières à protéger par des règles de dépendance (possibilité d'ajouter des tests d'architecture).

### ADR-016 — Analyse qualité : SonarQube Cloud
- **Contexte** : besoin d'un contrôle automatique de la qualité du code (bugs, failles, duplication, couverture) dans la CI, sans infrastructure supplémentaire à exploiter.
- **Décision** : SonarQube Cloud, analyse lancée par `backend-ci` après `mvn verify`, couverture fournie par JaCoCo, Quality Gate bloquant via `sonar.qualitygate.wait=true`.
- **Conséquences** : aucun serveur à maintenir ; dépendance à un service tiers et à ses limites de plan (dépôt privé à vérifier) ; le code est analysé par Sonar. Un SonarQube auto-hébergé reste possible plus tard (même configuration Maven, autre `sonar.host.url`, serveur accessible depuis le runner).
