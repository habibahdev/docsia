# 07 — Stratégie de tests

## 1. Principes

- Les tests **rapides et déterministes** s'exécutent à chaque *push* ; ceux qui appellent Gemini ou un site externe sont **isolés** (manuel/nocturne).
- Aucun test automatique de la CI n'appelle l'API Gemini réelle ni un site de documentation réel.
- On teste le comportement, pas l'implémentation ; un bug corrigé (`FIX-BUG`) s'accompagne d'un test de non-régression.
- **Les règles métier sont spécifiées en BDD (Cucumber) dès le départ** : les scénarios en français sont la documentation vivante des règles et font échouer la CI si une règle est cassée.

## 2. Pyramide

| Niveau | Cible | Outils | Exécution |
|---|---|---|---|
| **Scénarios métier (BDD)** | Règles de domaine sans infrastructure : versions, résolution, statut d'ingestion, rétention des conversations | Cucumber (Gherkin en français), JUnit Platform Suite, AssertJ | Chaque push |
| Unitaires | Chunking, nettoyage HTML, construction de prompts, fenêtre/résumé, mapping DTO | JUnit 5, AssertJ, Mockito | Chaque push |
| Slice Spring | Contrôleurs (validation, erreurs), repositories JPA | `@WebMvcTest`, `@DataJpaTest` | Chaque push |
| Intégration | Flux complet avec vraie base pgvector, Gemini simulé | Testcontainers (image pgvector), WireMock ou faux `ChatModel`/`EmbeddingModel` ; scénarios Cucumber d'intégration (`cucumber-spring`) | Chaque push (CI) |
| Évaluation RAG | Qualité réelle des réponses (golden set) | Gemini réel, secret CI | Manuel + nocturne |
| End-to-end | Parcours visiteur dans le navigateur | Playwright | Avant release / nocturne |
| Non fonctionnels | Charge légère, sécurité de base | Gatling ou k6, dépendances scannées | Avant release |

## 3. BDD avec Cucumber

### 3.1 Principe
- Les règles métier vivent dans le **domaine** (classes sans Spring ni JPA exécutable : `VersionPolicy`, `VersionNumber`, `VersionCatalog`, méthodes des entités). Les scénarios les exercent **sans base ni conteneur** : exécution en quelques secondes.
- Les scénarios sont écrits en **français** (`# language: fr`) avec les mots-clés `Fonctionnalité`, `Contexte`, `Scénario`, `Plan du scénario`, `Exemples`, `Soit`, `Quand`, `Alors`, `Et`.
- Un scénario décrit un **comportement observable** (« sans version précisée, la dernière version stable est utilisée »), jamais un détail d'implémentation.
- Chaque règle de [03](03-modele-de-donnees.md) §4 et chaque exigence impérative de [01](01-cahier-des-charges.md) (dont EF-05) a au moins un scénario.

### 3.2 Organisation

```
backend/src/test/
├── java/com/docsia/bdd/
│   ├── RunCucumberTest.java            # point d'entrée (Suite JUnit Platform)
│   ├── StableVersionSteps.java
│   ├── VersionResolutionSteps.java
│   ├── IngestionStatusSteps.java
│   └── ConversationRetentionSteps.java
└── resources/
    ├── junit-platform.properties       # glue, tags, rapports
    └── features/
        ├── versions-stables.feature
        ├── resolution-version.feature
        ├── ingestion-statut.feature
        ├── conversation-retention.feature
        └── rag-contexte.feature        # @wip
```

- **Une classe de steps par feature** : Cucumber crée une instance par scénario, donc aucun état ne fuit entre scénarios. Un état partagé entre classes de steps nécessiterait une extension d'injection (`cucumber-spring` ou PicoContainer) — non utilisée tant que les scénarios restent au niveau domaine.
- Les temps sont **explicites** dans les scénarios (`le "2026-12-01T10:00:00Z"`) : aucun test ne dépend de l'horloge système.

### 3.3 Configuration (`src/test/resources/junit-platform.properties`)

```properties
cucumber.glue=com.docsia.docsia.bdd
cucumber.filter.tags=not @wip
cucumber.publish.quiet=true
cucumber.plugin=pretty, \
  html:target/cucumber-reports/cucumber.html, \
  json:target/cucumber-reports/cucumber.json, \
  junit:target/cucumber-reports/cucumber.xml
```

`RunCucumberTest` (suffixe `Test`) est découvert par Surefire : les scénarios s'exécutent avec `mvn test` et `mvn verify`.

### 3.4 Étiquettes (tags)

| Tag | Signification |
|---|---|
| `@wip` | Scénario qui **spécifie une règle pas encore implémentée**. Exclu de la CI (`not @wip`). On retire le tag dans la même PR que l'implémentation |
| `@integration` | *(à venir)* Scénario nécessitant Spring et Testcontainers |
| `@slow` | *(à venir)* Scénario long, exécuté la nuit uniquement |

Règle d'or : **aucun scénario `@wip` ne reste ignoré sans carte Trello associée**. Les scénarios `@wip` actuels (`rag-contexte.feature`) couvrent : reformulation des questions de suivi (EF-05), garde « non trouvé » sans appel LLM, cohérence de version, isolation des conversations, sources réellement citées, un seul job d'ingestion actif, idempotence de l'ingestion, rate limiting.

### 3.5 Inventaire actuel (exécutés en CI)

| Feature | Exécutions | Règles couvertes |
|---|---|---|
| `versions-stables` | 11 exemples + 2 scénarios | Reconnaissance des versions stables, refus à l'enregistrement |
| `resolution-version` | 8 scénarios | Dernière stable par défaut, version précise, versions indisponibles, comparaison numérique, `READY` uniquement, version sans technologie |
| `ingestion-statut` | 6 exemples + 1 scénario | Seuil de 95 %, pages inchangées comptées comme réussies, arrêt anormal |
| `conversation-retention` | 5 scénarios | Expiration à 30 jours, prolongation par activité, unicité des identifiants, mémorisation de la portée |
| `erreurs-api` | 5 exemples + 2 scénarios | Statut HTTP et type d'erreur de chaque erreur métier, aucune fuite de détail interne |
| **Total** | **40 exécutions** | |

### 3.6 Ajouter une règle métier

1. Écrire le scénario dans la `.feature` concernée (ou en créer une), avec `@wip` si la règle n'est pas encore codée.
2. Implémenter les steps manquants (réutiliser les formulations existantes autant que possible).
3. Implémenter la règle dans le domaine ; retirer `@wip` ; vérifier le scénario au vert.
4. Mettre à jour [03](03-modele-de-donnees.md) §4 si la règle touche aux données.

### 3.7 Conventions de rédaction
- Titres de scénario en phrase complète, au présent : « Une version incomplète n'est pas proposée ».
- Utiliser `Plan du scénario` + `Exemples` dès qu'une règle a plusieurs cas limites.
- Éviter les parenthèses, `/` et `{` dans le texte des étapes : ils ont un sens dans les expressions Cucumber.
- Valeurs de statut et codes d'erreur **identiques à ceux du code et de l'API** (`READY`, `version-not-available`, …).
- Pas de logique dans les steps : ils appellent le domaine et vérifient le résultat.

### 3.8 Scénarios d'intégration (à venir)
Quand la couche service existera : `cucumber-spring` + Testcontainers (`@integration`) pour valider les mêmes règles de bout en bout (repositories, transactions, `clearLatestStable` puis marquage, un seul job `RUNNING` par technologie, purge des conversations expirées, filtre de version sur la recherche vectorielle).

## 4. Détail par domaine

### Ingestion
- Nettoyage : HTML de référence (fichiers dans `src/test/resources/html/`) → Markdown attendu (*golden files*).
- Chunking : blocs de code jamais coupés, taille dans la fourchette, fil d'Ariane présent, chevauchement correct.
- Versions stables : couvert en BDD (`versions-stables.feature`).
- Statut de job et de version : couvert en BDD (`ingestion-statut.feature`).
- Idempotence : deux ingestions successives = même nombre d'extraits ; page modifiée → anciens extraits remplacés (`@wip` puis intégration).
- Échecs : page 404, timeout, quota d'embedding → job `PARTIAL`, pas d'arrêt global.

### RAG
- `QueryRewriter` : appelé uniquement avec historique ; sortie nettoyée.
- `RetrievalService` : le filtre n'autorise jamais une autre version/technologie ; mode Auto = union des dernières stables.
- Garde « non trouvé » : aucun appel de génération quand aucun extrait ne passe le seuil.
- `PromptBuilder` : extraits numérotés, délimiteurs présents, budget de contexte respecté.
- Sources : la liste finale = extraits effectivement cités.

### Conversation
- Rétention, unicité d'identifiant, mémorisation de la portée : couverts en BDD (`conversation-retention.feature`).
- Question de suivi : l'historique est injecté ; la reformulation reçoit l'historique (`rag-contexte.feature`, `@wip`).
- Fenêtre glissante et déclenchement du résumé aux seuils définis.
- **Isolation** : deux conversations simultanées ne partagent aucun contenu.
- Purge des conversations expirées ; suppression en cascade des messages.

### API
- Validation (longueurs, UUID, champs manquants) → `400` au format *problem+json*.
- Erreurs métier : couvertes en BDD (erreurs-api.feature) et par GlobalExceptionHandlerTest ; chaque code de DomainException doit avoir une règle dans GlobalExceptionHandler, sinon l'erreur devient une 500 interne.`
- SSE : ordre des événements `meta` → `token`* → `sources` → `done`, et `error` en cas d'échec de flux.
- Rate limiting : au-delà du seuil → `429` + `Retry-After`.
- Admin : sans clé → `401`/`404` selon configuration.

### Frontend
- Tests de composants et de services Angular (runner par défaut de la version d'Angular utilisée) : saisie, service de lecture du flux SSE (avec un flux simulé), rendu Markdown assaini, sélecteur technologie/version, nouvelle conversation, persistance de l'identifiant de conversation.
- E2E (Playwright, backend avec faux Gemini) : question → réponse sourcée → question de suivi → changement de version.

## 5. Faux Gemini pour les tests

- Interfaces `ChatGateway` / `EmbeddingGateway` ([02](02-architecture.md)) : implémentations de test déterministes (embedding pseudo-aléatoire stable basé sur le texte, chat renvoyant une réponse canned).
- Tests de contrat côté HTTP avec WireMock pour vérifier la gestion des `429`, `5xx` et timeouts (retry/backoff).
- Profil `test` : clés factices dans `application-test.yml` ; la base vient de Testcontainers (`@ServiceConnection`).

## 6. Données de test

- Mini-corpus de 20–30 pages synthétiques et 2 « technologies » fictives (`tech-a`, `tech-b`, deux versions chacune) pour tester filtres et versions sans dépendre des vraies docs.
- Fixtures HTML réelles anonymisées/réduites pour le nettoyage.
- Golden set RAG : voir [06](06-rag-et-prompts.md) §6.

## 7. Seuils et règles

| Règle | Seuil |
|---|---|
| Scénarios Cucumber (hors `@wip`) | **100 % verts**, bloquants pour le merge |
| Qualité du code nouveau | **Quality Gate SonarQube respecté** (par défaut : couverture du code nouveau ≥ 80 %, duplication ≤ 3 %, aucun nouveau bug ni nouvelle faille ; seuils à vérifier dans ton organisation Sonar), bloquant en CI |
| Aucune régression du golden set | Rappel@K et fidélité ne baissent pas de plus de 2 points |
| Temps de la CI (build + tests) | < 10 minutes |
| Tests instables (*flaky*) | Corrigés ou mis en quarantaine sous 1 semaine, ticket `FIX-BUG` |
| Format du code | `mvn spotless:check` vert (appliquer `mvn spotless:apply` avant de commiter) |

## 8. Conventions

- Nommage : `NomClasseTest` (unitaires), `NomClasseIT` (intégration, via Failsafe), `*Steps` (steps Cucumber), `RunCucumberTest` (point d'entrée BDD).
- Style : *given / when / then* en commentaires courts dans les tests classiques ; une assertion métier par test.
- Un test = un comportement ; pas de dépendance à l'ordre d'exécution.
- Données : builders/fabriques de test plutôt que du JSON recopié partout ; instants fixes plutôt que `Instant.now()`.

## 9. Intégration CI

Workflow `backend-ci.yml` ([08](08-ci-cd-et-deploiement.md)) :
1. `mvn spotless:check` ;
2. `mvn verify` — exécute tests unitaires **et scénarios Cucumber** via Surefire ;
3. résumé des scénarios dans l'onglet *Actions* (`GITHUB_STEP_SUMMARY`) ;
4. publication des artefacts `cucumber-reports` (HTML, JSON, XML) et `surefire-reports`.

Le check `build-and-test` est **obligatoire** sur `main` : une règle métier cassée bloque le merge.

## 10. Dépendances de test

Déjà dans le `pom.xml` :

| Dépendance | Usage |
|---|---|
| Starters de test Spring Boot (actuator, data-jpa, validation, webmvc) | MockMvc, slices JPA |
| `spring-boot-testcontainers`, `testcontainers-junit-jupiter`, `testcontainers-postgresql` | Base PostgreSQL/pgvector réelle en test |
| `cucumber-bom` + `cucumber-java` + `cucumber-junit-platform-engine` | BDD |
| `junit-platform-suite` | Point d'entrée `RunCucumberTest` |
| `assertj-core` | Assertions |
| `spotless-maven-plugin` | Format (hors cycle de build, lancé à la main et en CI) |

À ajouter plus tard : WireMock (phase 3), `cucumber-spring` (scénarios d'intégration), maven-failsafe-plugin (phase 6), et ajoute jacoco-maven-plugin.
