# 10 — Conventions et contribution

## 1. Flux de travail

```
Trello (carte) → branche → commits → Pull Request → CI verte → revue → squash merge sur main
```

### Tableau Trello

| Liste | Signification |
|---|---|
| Backlog | Idées et tâches non planifiées |
| À faire | Prêtes, priorisées |
| En cours | Une carte à la fois par personne (limite WIP) |
| En revue | PR ouverte |
| Terminé | Mergé, critères remplis |

Chaque carte porte **une étiquette de type** (voir §3) et référence l'issue/PR GitHub quand elle existe.

## 2. Git

### Branches
- `main` : branche de production, toujours déployable, protégée.
- `develop` : branche principale de développement. Toutes les nouvelles fonctionnalités, corrections et améliorations sont développées à partir de cette branche.
- Branches de travail : créées depuis `develop`, selon la convention `<type>/<courte-description-en-kebab-case>`
  - `feat/ingestion-spring-boot`, `fix/rate-limit-header`, `docs/architecture`, `ci/backend-workflow`.

Une fois le travail terminé et les vérifications effectuées, la branche de travail est fusionnées dans `develop` via une Pull Request.

### Commits — Conventional Commits
Format : `<type>(<portée>): <description à l'impératif, en français ou anglais, cohérent>`

| Étiquette Trello | Type de commit | Usage |
|---|---|---|
| `FEAT` | `feat` | Nouvelle fonctionnalité |
| `FIX-BUG` | `fix` | Correction de bug |
| `TESTS` | `test` | Ajout/modification de tests |
| `CI` | `ci` | Pipelines, workflows |
| `DOCS` | `docs` | Documentation |
| `REFACTOR` | `refactor` | Restructuration sans changement de comportement |
| `CHORE` | `chore` | Maintenance, dépendances, outillage, config |

Portées usuelles : `chat`, `conversation`, `rag`, `ai`, `ingestion`, `version`, `admin`, `api`, `db`, `frontend`, `docker`, `deps`.

Exemples :
```
feat(ingestion): ignorer les pages dont le hash est inchangé
fix(rag): ne plus appeler le LLM quand aucun extrait ne dépasse le seuil
docs(api): documenter les événements SSE
```
Rupture de contrat : `feat(api)!: …` + paragraphe `BREAKING CHANGE:`.

### Pull Requests
- Titre au format d'un commit conventionnel (le *squash* en fait le message final).
- Petite et ciblée : une préoccupation par PR.
- Description : contexte, changements, comment tester, lien vers la carte Trello.
- Checklist du modèle `.github/pull_request_template.md` :
  - [ ] Tests ajoutés/mis à jour
  - [ ] Documentation mise à jour si le comportement ou l'API change
  - [ ] Pas de secret ni de donnée personnelle
  - [ ] CI verte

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

## 4. Definition of Done

Une carte est terminée quand :
1. Le code est mergé sur `main` via PR.
2. Les tests pertinents existent et passent ; la couverture ne baisse pas sous le seuil.
3. La documentation concernée est à jour.
4. Les critères d'acceptation de la carte sont vérifiés.
5. Aucun avertissement bloquant (linter, analyse statique).

## 5. Conventions de code Java

- **Java 21** : `record` pour les DTO, `sealed`/`switch` à motifs si pertinent, `Optional` en retour seulement (jamais en paramètre ni champ).
- **Style** : formatage automatisé (Spotless) ; imports explicites, pas de `*`.
- **Packages** : par domaine ([02](02-architecture.md) §3) ; pas de `utils` fourre-tout.
- **Injection** : par constructeur uniquement ; champs `final`.
- **Entités JPA** : jamais exposées par l'API ; `equals/hashCode` basés sur l'identifiant ; pas de logique métier lourde.
- **Transactions** : `@Transactional` sur la couche service, pas sur les contrôleurs.
- **Erreurs** : exceptions métier dédiées traduites en `ProblemDetail` par un `@RestControllerAdvice` unique.
- **Logs** : SLF4J, paramètres (`log.info("x {}", y)`), jamais de clé API ni de contenu de question en production.
- **Nommage** : classes en `PascalCase`, méthodes/variables en `camelCase`, constantes `UPPER_SNAKE_CASE`, tables et colonnes SQL en `snake_case`.
- **Configuration** : propriétés typées via `@ConfigurationProperties` (préfixe `docsia`), validées au démarrage.
- **Langue** : noms de code en anglais ; documentation et messages affichés au visiteur en français.

## 5 bis. Conventions Angular (frontend)

- **TypeScript strict** activé ; pas de `any` sans justification.
- Composants **standalone**, détection de changements `OnPush`, état local via **signaux** ; services injectables à portée racine pour l'accès à l'API.
- Arborescence par fonctionnalité : `src/app/chat/`, `src/app/shared/`, `src/app/core/` (services, intercepteurs, modèles d'API).
- Modèles TypeScript alignés sur les DTO de [04](04-api.md) (interfaces dédiées, pas de types implicites).
- Linter (ESLint) et formateur (Prettier) exécutés en CI ; nommage des fichiers selon le guide de style Angular (`chat-window.component.ts`).
- Accès HTTP centralisé dans des services ; erreurs `problem+json` converties en messages affichables.
- Aucun contournement de l'assainissement (`bypassSecurityTrust*`) sans revue sécurité.

## 6. Conventions API

- Routes en minuscules, pluriel pour les collections (`/conversations`), verbes HTTP standards.
- JSON en `camelCase` ; dates ISO-8601 UTC.
- Toute évolution de contrat est reflétée dans [04](04-api.md) dans la même PR.

## 7. Conventions de documentation

- Un document = un sujet ; numérotation conservée (`01-…`, `02-…`).
- Diagrammes en **Mermaid** (rendus nativement par GitHub).
- Les décisions structurantes sont ajoutées à [11](11-decisions-techniques.md) (ADR) ; on ne réécrit pas l'historique, on ajoute une ADR qui remplace.
- Une PR qui change le comportement met à jour la doc concernée.

## 8. Gestion des dépendances

- Versions pilotées par la BOM Spring Boot / Spring AI ; pas de version explicite pour ce qu'elles gèrent.
- Mises à jour via Dependabot ; une PR par groupe cohérent.
- Toute nouvelle dépendance justifiée dans la PR (besoin, alternatives, licence).
