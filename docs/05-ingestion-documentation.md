# 05 — Ingestion de la documentation officielle

L'ingestion transforme la documentation officielle en extraits vectorisés exploitables par le moteur RAG. C'est la **seule** source de connaissance de DocsIA : la qualité des réponses dépend directement de la qualité de ce pipeline.

## 1. Sources

### Phase 1 (MVP)

| Slug | Technologie | Site officiel (racine) | Remarques |
|---|---|---|---|
| `java-se` | Java SE | `docs.oracle.com`, `dev.java` | Versions = releases GA (8, 11, 17, 21, 25, …), LTS marquées |
| `spring-framework` | Spring Framework | `docs.spring.io` | Documentation de référence |
| `spring-boot` | Spring Boot | `docs.spring.io` | Documentation de référence |
| `spring-data-jpa` | Spring Data JPA | `docs.spring.io` | |
| `spring-security` | Spring Security | `docs.spring.io` | |

### Phase 2 (extensions envisagées)
Hibernate ORM, Jakarta EE, Maven, JUnit 5, Spring AI, Spring Cloud.

> ⚠️ **À faire avant d'ingérer chaque source** : lire ses conditions d'utilisation/licence et son `robots.txt`, et consigner le résultat dans `docs/sources.md` (une ligne par source : licence, date de vérification, décision). Les patterns d'URL exacts par version sont à confirmer lors de l'écriture de chaque adaptateur : ils changent selon les sites et les époques.

Principes :
- **Officiel uniquement** : les domaines autorisés sont en liste blanche (aussi une protection SSRF, voir [12](12-securite-et-confidentialite.md)).
- **Attribution** : chaque réponse cite l'URL de la page d'origine ; le texte brut n'est pas republié par l'API.
- Les sources disposant d'un dépôt de sources ouvert (ex. fichiers AsciiDoc versionnés par tag) peuvent être ingérées depuis le dépôt plutôt que par crawl HTML, si la licence le permet : contenu plus propre et version non ambiguë.

## 2. Définition de « version stable »

| Technologie | Règle |
|---|---|
| Spring (semver) | `^\d+\.\d+(\.\d+)?$` sans qualificatif. Exclus : `-M\d`, `-RC\d`, `-SNAPSHOT`, `-alpha`, `-beta` |
| Java SE | Release en disponibilité générale. Exclus : *early-access* et releases à venir |

- Le rejet est appliqué **trois fois** : à la découverte (adaptateur), à l'enregistrement (`CHECK` SQL, voir [03](03-modele-de-donnees.md)) et à l'API (`422`).
- `is_latest_stable` = plus haute version stable `READY` de la technologie (comparaison numérique, pas alphabétique : `4.10 > 4.9`).
- **Fenêtre de versions** (configurable, `docsia.ingestion.versions-window`) : ne conserver que les N dernières lignes mineures (+ les versions LTS pour Java), pour borner volume et coût d'embedding.

## 3. Pipeline

```mermaid
flowchart LR
    A[Découverte des versions] --> B[Filtre stable + fenêtre]
    B --> C[Découverte des pages]
    C --> D[Téléchargement]
    D --> E[Extraction du contenu principal]
    E --> F[Conversion Markdown]
    F --> G{Hash modifié ?}
    G -- non --> Z[Ignorer]
    G -- oui --> H[Découpage en chunks]
    H --> I[Embeddings Gemini]
    I --> J[Upsert pgvector]
    J --> K[Mise à jour doc_page / doc_version]
```

| Étape | Détail |
|---|---|
| **Découverte des versions** | Chaque `SourceAdapter` expose `discoverVersions()` ; résultat comparé à `doc_version` |
| **Découverte des pages** | `discoverPages(version)` via sitemap, table des matières ou index de navigation |
| **Téléchargement** | Client HTTP « poli » : `User-Agent` explicite, respect de `robots.txt`, débit limité (ex. 2 req/s/domaine), timeout, 3 tentatives avec backoff exponentiel |
| **Extraction** | Ne garder que le contenu principal : supprimer navigation, en-têtes/pieds, barres latérales, scripts, bannières |
| **Conversion Markdown** | Conserver titres, listes, tableaux, liens, **blocs de code avec leur langage** |
| **Hash** | SHA-256 du Markdown nettoyé ; identique à `doc_page.content_hash` → page ignorée |
| **Découpage** | Voir §4 |
| **Embeddings** | Par lots ; modèle d'embedding Gemini ; dimension de sortie fixée (768) ; limitation de débit côté client |
| **Upsert** | Dans une transaction par page : supprimer les anciens extraits (`metadata.doc_page_id`), insérer les nouveaux, mettre à jour `doc_page` |
| **Finalisation** | `READY` si ≥ 95 % des pages en succès (seuil configurable), sinon `DEGRADED` ; recalcul de `is_latest_stable` |

## 4. Règles de découpage (chunking)

1. Découper selon la **structure** : sections `h1`–`h3` d'abord, puis paragraphes si une section est trop longue.
2. Taille cible **500 à 800 tokens**, chevauchement **10 à 15 %** entre extraits d'une même section.
3. Un **bloc de code n'est jamais coupé** ; s'il dépasse la taille maximale, il forme un extrait à part, accompagné de sa phrase d'introduction.
4. Chaque extrait commence par un **fil d'Ariane** : `Spring Boot 4.1 > Core Features > Externalized Configuration`. Il améliore la recherche et le prompt.
5. Les tableaux sont conservés entiers (en Markdown) quand c'est possible.
6. Les extraits trop courts (< 50 tokens, hors titres informatifs) sont fusionnés avec le voisin.
7. Métadonnées de chaque extrait : voir [03](03-modele-de-donnees.md) §2 (`technology`, `version`, `doc_page_id`, `url` avec ancre, `title`, `section_path`, `chunk_index`, `has_code`).

## 5. Planification et déclenchement

| Mode | Fonctionnement |
|---|---|
| **Planifié** | `@Scheduled` quotidien (nuit) : découvre les nouvelles versions stables, ingère les nouvelles, ré-ingère les pages modifiées des versions existantes. Désactivable (`docsia.ingestion.scheduler.enabled`) |
| **Manuel** | `POST /admin/ingestions` ([04](04-api.md)), avec `force` optionnel |
| **Concurrence** | Un seul job actif par technologie |

## 6. Gestion des erreurs

| Situation | Comportement |
|---|---|
| Page 404 / timeout / HTML inattendu | 3 tentatives, puis page marquée en échec ; le job continue |
| Quota ou erreur Gemini pendant l'embedding | Pause avec backoff ; reprise ; si persistant, job `PARTIAL` ou `FAILED` |
| Redémarrage pendant un job | Jobs `RUNNING` repris/marqués `FAILED` au démarrage ; relance sûre grâce à l'idempotence |
| Page supprimée à la source | Extraits et `doc_page` supprimés à la fin du job (pages non revues) |
| Nouvelle version incomplète | Reste `DEGRADED` : **non proposée par défaut** tant qu'elle n'est pas `READY` |

## 7. Qualité du corpus

- Après chaque ingestion : contrôles automatiques (aucun extrait vide, `technology`/`version` présents, nombre d'extraits par page plausible, aucun marqueur de version non stable).
- **Requêtes de sondage** (« smoke queries ») par technologie : quelques questions dont on connaît la page attendue ; le job signale si elle n'est pas dans le top-K.
- Estimer le **coût d'embedding** avant une première ingestion complète : nombre total de tokens × tarif du modèle.

## 8. Ajouter une nouvelle technologie

1. Vérifier licence et `robots.txt` ; consigner dans `docs/sources.md`.
2. Implémenter `SourceAdapter` (découverte des versions et des pages, extraction spécifique si besoin).
3. Déclarer la technologie (migration Flyway ou endpoint d'admin) et son domaine en liste blanche.
4. Ajouter des tests (HTML de référence, découpage) et des requêtes de sondage.
5. Lancer l'ingestion et valider avec le jeu d'évaluation ([06](06-rag-et-prompts.md)).
