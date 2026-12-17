# 04 — API REST

Base : `/api/v1` — JSON UTF-8 — **aucune authentification** pour les routes publiques. Les routes `/admin` exigent l'en-tête `X-Admin-Key`.

La spécification OpenAPI sera générée depuis le code et exposée sur `/v3/api-docs` (Swagger UI en profil `dev` uniquement).

## 1. Vue d'ensemble

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/chat` | Poser une question (réponse complète) |
| `POST` | `/chat/stream` | Poser une question (streaming SSE) |
| `GET` | `/technologies` | Technologies disponibles |
| `GET` | `/technologies/{slug}/versions` | Versions stables disponibles d'une technologie |
| `GET` | `/conversations/{id}/messages` | Historique d'une conversation |
| `DELETE` | `/conversations/{id}` | Supprimer une conversation |
| `POST` | `/admin/ingestions` | Lancer une ingestion |
| `GET` | `/admin/ingestions` | Lister les jobs d'ingestion |
| `GET` | `/admin/ingestions/{id}` | Détail d'un job |
| `GET` | `/actuator/health` | Santé (base, Gemini) |

## 2. Chat

### Requête (`POST /chat` et `POST /chat/stream`)

| Champ | Type | Obligatoire | Règles |
|---|---|---|---|
| `question` | string | oui | 3 à 1000 caractères après `trim` |
| `conversationId` | UUID | non | Absent = nouvelle conversation |
| `technology` | string | non | Slug existant et activé ; absent = valeur de la conversation, sinon Auto |
| `version` | string | non | Nécessite une technologie ; version stable et `READY` ; absent = valeur de la conversation, sinon dernière stable |

```json
{
  "conversationId": "3f0c1c9e-8a4d-4b7e-9d52-1c2a6f0b7e11",
  "question": "Et avec Spring Boot ?",
  "technology": "spring-boot",
  "version": "4.1"
}
```

### Réponse `200` (`POST /chat`)

```json
{
  "conversationId": "3f0c1c9e-8a4d-4b7e-9d52-1c2a6f0b7e11",
  "messageId": "b1d6a0e2-5c3f-4e8a-8f3d-2a9e4c7d1f00",
  "answered": true,
  "answer": "### Réponse\n…\n### Exemple\n…\n### Explication\n…",
  "technology": "spring-boot",
  "version": "4.1",
  "sources": [
    {
      "id": "S1",
      "title": "Titre de la page",
      "url": "https://…",
      "section": "Section > Sous-section",
      "technology": "spring-boot",
      "version": "4.1"
    }
  ]
}
```

- `answered = false` : la documentation ne permet pas de répondre ; `answer` contient le message standard et `sources` est vide.
- `technology` et `version` indiquent la **portée effectivement utilisée** (utile en mode Auto et pour afficher la version par défaut).

### Streaming (`POST /chat/stream`)

Réponse `Content-Type: text/event-stream`. Le client lit le flux avec `fetch` (pas `EventSource`).

| Événement | Données | Moment |
|---|---|---|
| `meta` | `{conversationId, messageId, technology, version}` | Premier événement |
| `token` | `{text}` | Fragment de la réponse, répété |
| `sources` | `[{id,title,url,section,technology,version}]` | Après la génération |
| `done` | `{answered, latencyMs}` | Dernier événement |
| `error` | Objet *problem* (voir §6) | En cas d'échec en cours de flux |

```
event: meta
data: {"conversationId":"3f0c…","messageId":"b1d6…","technology":"spring-boot","version":"4.1"}

event: token
data: {"text":"### Réponse\n"}

event: done
data: {"answered":true,"latencyMs":4120}
```

## 3. Technologies et versions

### `GET /technologies`
```json
[
  {
    "slug": "spring-boot",
    "name": "Spring Boot",
    "latestStableVersion": "4.1"
  }
]
```

### `GET /technologies/{slug}/versions`
```json
{
  "technology": "spring-boot",
  "latestStable": "4.1",
  "versions": [
    { "version": "4.1", "latest": true,  "lts": false, "releasedAt": null },
    { "version": "3.5", "latest": false, "lts": false, "releasedAt": null }
  ]
}
```

- `slug` : `[a-z0-9-]{1,50}`, sinon `400 validation`.
- `latestStableVersion` vaut `null` tant qu'aucune version n'est prête.

Seules les versions `READY` et stables sont listées.

## 4. Conversations

- `GET /conversations/{id}/messages` → `200` liste chronologique `[{id, role, content, sources, answered, createdAt}]` ; `404` si inconnue ou expirée.
- `DELETE /conversations/{id}` → `204` (idempotent : `204` même si déjà supprimée).
- `GET /conversations/{id}/messages` renvoie `Cache-Control: no-store` (l'identifiant est un jeton d'accès).
- Un `id` qui n'est pas un UUID donne `400 validation`.
- `sources` est un tableau JSON (copié tel quel depuis la base) ; `null` pour les messages de l'utilisateur.

## 5. Administration

Protégée par `X-Admin-Key` (valeur = `DOCSIA_ADMIN_KEY`). Si la variable n'est pas définie, les routes `/admin/**` sont **désactivées** (`404`).

### `POST /admin/ingestions`
```json
{ "technology": "spring-boot", "version": "4.1", "force": false }
```
- `version` absent : toutes les versions stables de la fenêtre configurée.
- `force = true` : ignorer le hash et ré-indexer toutes les pages.
- Réponse `202` : `{ "jobId": "…", "status": "RUNNING" }`. Un seul job actif par technologie (`409` sinon).

### `GET /admin/ingestions/{id}`
```json
{
  "id": "…",
  "technology": "spring-boot",
  "version": "4.1",
  "trigger": "MANUAL",
  "status": "PARTIAL",
  "pagesTotal": 312,
  "pagesOk": 305,
  "pagesFailed": 4,
  "pagesSkipped": 3,
  "startedAt": "2026-12-13T09:00:00Z",
  "finishedAt": "2026-12-13T09:12:41Z"
}
```

## 6. Erreurs

Format **RFC 9457** (`application/problem+json`, `ProblemDetail` de Spring).

```json
{
  "type": "urn:docsia:error:version-not-available",
  "title": "Version indisponible",
  "status": 422,
  "detail": "La version « 9.9 » de spring-boot n'est pas disponible.",
  "availableVersions": ["4.1", "3.5"]
}
```

| HTTP | `type` (urn:docsia:error:…) | Cas |
|---|---|---|
| 400 | `validation` | Question trop courte/longue, UUID invalide, champ inconnu |
| 404 | `conversation-not-found` | Conversation inconnue ou expirée |
| 404 | `technology-not-found` | Slug inconnu ou désactivé |
| 409 | `ingestion-already-running` | Job déjà actif |
| 422 | `version-not-available` | Version inexistante, non stable ou non indexée |
| 422 | `version-requires-technology` | `version` fournie sans `technology` |
| 422 | `no-version-available` | La technologie n'a encore aucune version prête |
| 429 | `rate-limited` | Trop de requêtes ; en-tête `Retry-After` |
| 502 | `ai-provider-error` | Réponse invalide de Gemini |
| 503 | `ai-unavailable` | Gemini indisponible ou quota épuisé (après retries) |
| 500 | `internal` | Erreur inattendue (message générique, détails dans les logs) |

## 7. Règles transverses

- **Rate limiting** : 20 requêtes/minute/IP sur `/chat*` (configurable). En-têtes `X-RateLimit-Remaining` et `Retry-After`.
- **CORS** : origines autorisées via `DOCSIA_CORS_ORIGINS` ; jamais `*` en production.
- **Corrélation** : en-tête `X-Request-Id` accepté ou généré, renvoyé dans la réponse et présent dans les logs.
- **Idempotence** : `DELETE` idempotent ; `POST /chat` ne l'est pas (chaque appel ajoute des messages).
- **Versionnement** : préfixe `/api/v1` ; toute rupture de contrat crée `/api/v2`.
- **Sécurité des réponses** : le champ `answer` est du Markdown **non fiable** ; le frontend doit l'assainir avant rendu (voir [12](12-securite-et-confidentialite.md)).
