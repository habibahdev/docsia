# 10 — Conventions et contribution

## 1. Flux de travail

```
Trello (carte) → branche → commits → Pull Request → CI verte + revue Copilot → revue humaine → squash merge sur main
```

Chaque étape est outillée : le titre de PR est vérifié (`pr-title`), le format et les tests (dont les scénarios Cucumber) par `backend-ci`, la revue automatique par Copilot ([08](08-ci-cd-et-deploiement.md) §3). La décision de fusionner reste humaine.

### Tableau Trello

| Liste | Signification |
|---|---|
| Backlog | Idées et tâches non planifiées |
| À faire | Prêtes, priorisées |
| En cours | Une carte à la fois par personne (limite WIP) |
| En revue | PR ouverte (CI et revue Copilot en cours ou à traiter) |
| Terminé | Mergé, Definition of Done remplie |

Chaque carte porte **une étiquette de type** (§3) et référence la PR GitHub quand elle existe. Un scénario Cucumber `@wip` est toujours rattaché à une carte (voir §7).

## 2. Git

### Branches
- `main` : toujours déployable, protégée (PR obligatoire, checks verts).
- Branches de travail : `<type>/<courte-description-en-kebab-case>`
  - `feat/ingestion-spring-boot`, `fix/rate-limit-header`, `docs/architecture`, `ci/backend-workflow`, `test/version-resolution`.
- Une branche = une carte. Branche courte : fusionnée en quelques jours, supprimée après merge.

### Commits — Conventional Commits
Format : `<type>(<portée>): <description à l'impératif>` (français ou anglais, mais cohérent dans tout le dépôt : **français** pour les descriptions).

| Étiquette Trello | Type de commit | Usage |
|---|---|---|
| `FEAT` | `feat` | Nouvelle fonctionnalité |
| `FIX-BUG` | `fix` | Correction de bug |
| `TESTS` | `test` | Ajout/modification de tests |
| `CI` | `ci` | Pipelines, workflows |
| `DOCS` | `docs` | Documentation |
| `REFACTOR` | `refactor` | Restructuration sans changement de comportement |
| `CHORE` | `chore` | Maintenance, dépendances, outillage, configuration |

Portées usuelles : `chat`, `conversation`, `rag`, `ai`, `ingestion`, `version`, `admin`, `api`, `db`, `frontend`, `docker`, `deps`, `bdd`.

Exemples :
```
feat(ingestion): ignorer les pages dont le hash est inchangé
fix(rag): ne plus appeler le LLM quand aucun extrait ne dépasse le seuil
test(bdd): ajouter les scénarios de résolution de version
docs(api): documenter les événements SSE
```
Rupture de contrat : `feat(api)!: …` + paragraphe `BREAKING CHANGE:`.

### Pull Requests
- **Titre au format d'un commit conventionnel** : le workflow `pr-title` le vérifie, et il devient le message du commit *squash*.
- Petite et ciblée : une préoccupation par PR (indicatif : moins de 400 lignes modifiées hors fichiers générés).
- Description : contexte, changements, comment tester, lien vers la carte Trello.
- Le modèle `.github/pull_request_template.md` contient la checklist :
  - [ ] Titre conforme aux Conventional Commits
  - [ ] Tests ajoutés/mis à jour (scénario Cucumber pour toute règle métier)
  - [ ] Documentation mise à jour si le comportement, l'API ou la configuration change
  - [ ] Pas de secret ni de donnée personnelle
  - [ ] CI verte
  - [ ] Commentaires de la revue Copilot vérifiés, traités ou justifiés
- Merge par **squash** uniquement ; historique linéaire.

## 3. Étiquettes

| Étiquette | Couleur suggérée | Définition |
|---|---|---|
| `FEAT` | vert | Fonctionnalité visible ou capacité nouvelle |
| `FIX-BUG` | rouge | Comportement incorrect à corriger |
| `TESTS` | jaune | Tests seuls (sans changement fonctionnel) |
| `CI` | bleu | Intégration/livraison continues |
| `DOCS` | violet | Documentation |
| `REFACTOR` | orange | Amélioration interne du code |
| `CHORE` | gris | Maintenance et tâches techniques diverses |

## 4. Revue de code

### Revue automatique (Copilot)
- Déclenchée automatiquement sur chaque PR par le ruleset de `main`, avec les règles des fichiers `.github/copilot-instructions.md` et `.github/instructions/*.instructions.md`.
- Elle est **consultative** : ses commentaires ne bloquent pas et ne comptent pas comme approbation.
- Pour chaque commentaire : **vérifier** (le problème est-il réel ? l'API proposée existe-t-elle vraiment dans nos versions ?), puis **corriger**, ou **répondre en une phrase** en cas de refus justifié, puis résoudre la conversation.
- Un commentaire répétitivement faux, ou une règle manquante, se corrige **dans les instructions** (même PR que le changement de convention), pas par contournement ponctuel.

### Revue humaine
Le relecteur vérifie ce qu'un outil voit mal :
- la PR répond-elle à la carte et à ses critères d'acceptation ?
- les règles métier sont-elles dans le domaine et couvertes par un scénario ?
- la conception tient-elle (responsabilités, dépendances entre packages) ?
- rien n'est inventé : propriétés, API, versions, URL, affirmations de documentation ;
- aucun secret, aucune donnée personnelle, aucun contenu de question dans les logs ;
- la documentation concernée est à jour.

Principes : commentaires précis et courtois ; distinguer **bloquant** (« à corriger ») et **suggestion** (« nit ») ; PR relue sous 2 jours ouvrés.

## 5. Definition of Done

Une carte est terminée quand :
1. Le code est mergé sur `main` via PR (checks `build-and-test` et `conventional-title` verts).
2. Les tests pertinents existent et passent ; **toute règle métier créée ou modifiée a son scénario Cucumber** ; la couverture ne baisse pas sous le seuil ([07](07-strategie-de-tests.md)).
3. Les commentaires de la revue Copilot sont traités ou justifiés.
4. La documentation concernée est à jour (`docs/`, README, instructions Copilot si une convention change).
5. Les critères d'acceptation de la carte sont vérifiés.
6. Aucun avertissement bloquant (format Spotless, analyses).

## 6. Principes de conception

Ces principes sont appliqués en revue (humaine et Copilot). Ils sont volontairement concrets pour être vérifiables.

| Principe | Règle appliquée dans DocsIA |
|---|---|
| **Ne rien inventer** | Aucune API, propriété, dépendance, version, URL ou affirmation sans source ou vérification. Un doute se note « à vérifier » dans la doc ou la PR, il ne se comble pas par une supposition. Côté produit : le modèle ne répond qu'à partir des extraits fournis ; les sources sont construites par le backend |
| **S — Responsabilité unique** | Une classe = une raison de changer (ex. `QueryRewriter` ne fait pas la recherche) |
| **O — Ouvert/fermé** | Nouvelle technologie = nouvel `SourceAdapter`, sans modifier le moteur RAG |
| **L — Substitution** | Les implémentations de `ChatGateway`/`EmbeddingGateway` (Gemini, faux de test) sont interchangeables sans surprise |
| **I — Ségrégation des interfaces** | Petites interfaces ciblées plutôt qu'une interface « fourre-tout » |
| **D — Inversion des dépendances** | Le domaine et le RAG dépendent d'abstractions ; Gemini n'est connu que du package `ai` |
| **DRY** | Une règle métier vit à un seul endroit (le domaine). Duplication de 3 lignes similaires ou plus = candidate à extraction |
| **Clean Code** | Noms explicites, méthodes courtes (≈ 30 lignes), 3 paramètres maximum, pas de nombre magique, pas de code mort, pas de commentaire qui répète le code, pas de `catch` vide |
| **KISS / YAGNI** | Pas d'abstraction ni de fonctionnalité « au cas où » ; on généralise à la deuxième occurrence réelle |

Un refus motivé d'une règle est possible (« voulu : voir ADR-005 ») ; il se documente dans la PR ou dans un ADR.

## 7. Tests et BDD

Détail complet dans [07](07-strategie-de-tests.md). Règles de contribution :
- **Règle métier ⇒ scénario Cucumber** (`backend/src/test/resources/features`, en français). Le scénario est écrit avant ou avec le code.
- Un scénario d'une règle **pas encore implémentée** porte `@wip`, est exclu de la CI et est **lié à une carte Trello** ; on retire `@wip` dans la PR qui implémente la règle.
- Valeurs de statut et codes d'erreur des scénarios **identiques** à ceux du code et de l'API.
- Temps fixes (`Instant.parse`), jamais d'horloge système ni de `sleep`.
- Aucun appel réel à Gemini ni à un site externe dans les tests automatiques ; utiliser les faux ou WireMock.
- Un bug corrigé (`FIX-BUG`) = un test de non-régression.

## 8. Conventions de code Java

- **Java 21** : `record` pour les DTO, `switch` à motifs si pertinent ; `Optional` en valeur de retour uniquement (jamais en paramètre ni en champ) ; jamais de `null` pour une collection.
- **Format** : Google Java Format via Spotless. Avant chaque commit : `mvn spotless:apply` (dans `backend/`) ; la CI exécute `spotless:check`.
- **Packages** : par domaine ([02](02-architecture.md) §3) ; dépendances autorisées : `chat` → `rag`/`conversation`/`version` ; `rag` → `ai`/`conversation`/`version` ; `ingestion` → `ai`/`version` ; `common` ne dépend de rien ; aucun cycle. Pas de package `utils` fourre-tout.
- **Contrôleurs fins** : validation, appel d'un service, DTO. Jamais d'entité JPA dans une réponse d'API.
- **Injection** par constructeur uniquement ; champs `final` ; pas de `@Autowired` sur champ.
- **Entités JPA** : constructeur `protected` sans argument, fabriques/constructeurs métier, associations `LAZY`, `equals/hashCode` fondés sur l'identifiant, enums en `EnumType.STRING`. Pas de logique métier lourde, mais les invariants simples restent dans l'entité.
- **Schéma** : Hibernate en `validate` ; tout changement de colonne passe par une **migration Flyway** (jamais de modification d'une migration déjà fusionnée) — [03](03-modele-de-donnees.md).
- **Transactions** : `@Transactional` sur la couche service, pas sur les contrôleurs.
- **Erreurs** : exceptions héritant de `DomainException` avec un code stable, traduites par un unique `@RestControllerAdvice` en `ProblemDetail` ; pas de `catch (Exception)` générique ; pas de stack trace envoyée au client.
- **Temps** : passer un `Instant` ou injecter un `Clock` ; pas de `Instant.now()` dans le domaine.
- **Configuration** : `@ConfigurationProperties` (préfixe `docsia`) validées au démarrage ; pas de `@Value` dispersés ni de valeur en dur.
- **IA** : aucun appel direct à Gemini hors du package `ai` ; toute recherche vectorielle filtre par technologie **et** version.
- **Appels externes** : timeout, retry avec backoff, limitation de débit, domaines en liste blanche.
- **Logs** : SLF4J avec paramètres ; jamais de clé API, de `X-Admin-Key`, de contenu de question/réponse (production) ni de `conversationId` complet.
- **Nommage** : classes `PascalCase`, méthodes/variables `camelCase`, constantes `UPPER_SNAKE_CASE`, tables et colonnes SQL `snake_case`. Noms de code en **anglais** ; documentation et messages visibles par le visiteur en **français**.

## 9. Conventions Angular (frontend)

- **TypeScript strict** ; pas de `any` sans justification ; interfaces alignées sur les DTO de [04](04-api.md).
- Composants **standalone**, détection de changements `OnPush`, état local via **signaux** ; pas de logique métier dans les composants (elle va dans des services).
- Arborescence par fonctionnalité : `src/app/chat/`, `src/app/shared/`, `src/app/core/` (services, intercepteurs, modèles d'API).
- Accès HTTP centralisé dans des services ; erreurs `problem+json` converties en messages affichables.
- Flux SSE lu via `fetch` + `ReadableStream` avec `AbortController` (pas d'`EventSource`, car `POST`).
- Rendu Markdown **assaini** ; jamais de `bypassSecurityTrust*` sur du contenu généré sans revue sécurité.
- Aucun secret côté frontend ; l'identifiant de conversation est le seul état persisté (`localStorage`).
- ESLint et Prettier exécutés en CI ; fichiers nommés selon le guide de style Angular (`chat-window.component.ts`).
- Accessibilité : labels, navigation clavier, contrastes, réponse annoncée aux lecteurs d'écran.

## 10. Conventions API

- Préfixe `/api/v1` ; routes en minuscules, pluriel pour les collections (`/conversations`), verbes HTTP standards.
- JSON en `camelCase` ; dates ISO-8601 en UTC ; erreurs au format `application/problem+json` avec des codes `urn:docsia:error:<code>`.
- Toute évolution de contrat est reflétée dans [04](04-api.md) **dans la même PR**.

## 11. Conventions de documentation

- Un document = un sujet ; numérotation conservée (`01-…`, `02-…`).
- Diagrammes en **Mermaid** (rendus nativement par GitHub) ; blocs de code avec leur langage ; liens relatifs valides.
- Les décisions structurantes sont ajoutées à [11](11-decisions-techniques.md) (ADR) ; on n'en réécrit pas l'historique, on ajoute un ADR qui remplace.
- Exactitude d'abord : un point non vérifié est marqué **« à vérifier »** ; aucune URL, version ni chiffre inventés.
- Une PR qui change le comportement, l'API, le schéma ou la configuration met à jour la doc concernée ([03](03-modele-de-donnees.md), [04](04-api.md), [09](09-configuration.md)…).
- Une convention modifiée ici est répercutée dans les **instructions Copilot** (`.github/`), dans la même PR.

## 12. Secrets et configuration

- Aucun secret dans le dépôt, les logs, les captures ou les exemples : `.env` est ignoré par Git, seul `.env.example` (valeurs vides) est versionné ([09](09-configuration.md)).
- Secret commité par erreur : **révoquer immédiatement**, puis nettoyer l'historique ; supprimer le fichier ne suffit pas ([12](12-securite-et-confidentialite.md) §5).

## 13. Gestion des dépendances

- Versions pilotées par la BOM Spring Boot / Spring AI ; pas de version explicite pour ce qu'elles gèrent.
- Mises à jour via **Dependabot** : une PR par groupe cohérent. Les montées de version de **Spring Boot** et de **Spring AI** se font ensemble et à la main (compatibilité des BOM).
- Toute nouvelle dépendance est justifiée dans la PR : besoin, alternatives étudiées, licence, compatibilité avec Spring Boot 4.1 / Spring AI 2.0 (**vérifiée**, pas supposée).
- Les actions GitHub tierces non officielles sont épinglées sur un SHA de commit.