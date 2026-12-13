# 08 — CI/CD et déploiement

## 1. Workflows GitHub Actions

Fichiers dans `.github/workflows/`.

| Fichier | Déclencheur | Contenu |
|---|---|---|
| `backend-ci.yml` | PR et push sur `main`, si `backend/**` change | Java 21, cache Maven, format (Spotless), `mvn verify` (unitaires + intégration Testcontainers), JaCoCo, upload des rapports |
| `frontend-ci.yml` | PR et push sur `main`, si `frontend/**` change | `npm ci` avec cache, `ng lint`, `ng test` (mode sans interface), `ng build` en production |
| `docker-build.yml` | Push sur `main` et tags `v*` | Build des images, scan de vulnérabilités, publication sur GHCR |
| `codeql.yml` | PR + hebdomadaire | Analyse statique de sécurité (Java, JS/TS) |
| `rag-eval.yml` | Manuel + nocturne | Golden set avec Gemini réel (secret), rapport en artefact ; ne bloque pas les PR |
| `deploy-staging.yml` | Push sur `main` (après CI verte) | Déploiement automatique en staging |
| `deploy-prod.yml` | Tag `v*` + approbation manuelle | Déploiement en production |
| Dependabot (`.github/dependabot.yml`) | Hebdomadaire | Maven, npm, GitHub Actions, Docker |

### Règles
- Les jobs backend et frontend sont **indépendants** et parallèles ; un filtre de chemins évite les builds inutiles.
- **Protection de `main`** : PR obligatoire, checks `backend-ci` et `frontend-ci` verts, 1 revue (ou auto-revue assumée si seul), historique linéaire (squash merge).
- Les secrets ne sont jamais exposés aux PR provenant de forks.
- Le job `rag-eval` utilise une clé Gemini dédiée avec quota plafonné.

### Esquisse de `backend-ci.yml`
```yaml
name: backend-ci
on:
  pull_request:
    paths: ["backend/**", ".github/workflows/backend-ci.yml"]
  push:
    branches: [main]
    paths: ["backend/**"]
jobs:
  build:
    runs-on: ubuntu-latest
    defaults: { run: { working-directory: backend } }
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: 21, cache: maven }
      - run: mvn -B verify
      - uses: actions/upload-artifact@v4
        if: always()
        with: { name: backend-reports, path: backend/target/site/jacoco }
```
> Versions des actions à vérifier lors de l'implémentation (utiliser les dernières majeures stables).

## 2. Versionnement et releases

- **SemVer** : `MAJEUR.MINEUR.CORRECTIF`. Avant `1.0.0`, les ruptures sont possibles en mineur.
- Release = tag Git `vX.Y.Z` sur `main` → build d'images taguées `X.Y.Z` et `latest` (GHCR) → déploiement production après approbation.
- `CHANGELOG.md` tenu depuis les commits conventionnels ([10](10-conventions-et-contribution.md)).
- Le `pom.xml` passe de `0.0.1-SNAPSHOT` à la version de release au moment du tag.

## 3. Environnements

| Environnement | Usage | Particularités |
|---|---|---|
| `local` | Développement | `docker compose`, Swagger UI actif, ingestion limitée à un petit corpus |
| `ci` | Tests | Testcontainers, faux Gemini |
| `staging` | Validation avant production | Données réelles réduites, clé Gemini dédiée |
| `prod` | Public | Swagger désactivé, CORS restreint, admin protégé, logs JSON |

## 4. Images Docker

- **Backend** : build multi-stage (Maven → JRE 21), utilisateur non-root, `HEALTHCHECK` sur `/actuator/health`, JVM réglée pour les conteneurs (`-XX:MaxRAMPercentage`).
- **Frontend** : build multi-stage (Node → `ng build` en production → Nginx) ; configuration Nginx avec repli sur `index.html` pour le routage Angular et en-têtes de sécurité.
- **Base** : image officielle pgvector (version majeure de PostgreSQL figée, jamais `latest`).
- Tags immuables par version ; scan de vulnérabilités avant publication.

## 5. Hébergement

Décision ouverte (voir [ADR-014](11-decisions-techniques.md)). Contraintes à respecter quel que soit le choix :
- Docker Compose ou équivalent, volume persistant pour PostgreSQL ;
- TLS via reverse proxy (Caddy, Traefik ou Nginx) ;
- sortie HTTPS vers l'API Gemini et les sites de documentation ;
- secrets fournis par l'environnement, pas par le dépôt.

Option de départ simple : un VPS + Docker Compose + reverse proxy Caddy (TLS automatique).

## 6. Sauvegardes et reprise

| Donnée | Stratégie |
|---|---|
| Conversations | `pg_dump` quotidien, rétention 7 jours (données peu critiques) |
| Extraits vectoriels | **Reconstructibles** par ré-ingestion ; sauvegarde optionnelle pour accélérer la reprise |
| Configuration | Versionnée (sans secrets) |
| Test de restauration | Une fois avant la mise en production, puis trimestriel |

## 7. Observabilité

- **Logs** JSON avec `requestId`, sans contenu des questions en niveau `INFO` en production (voir [12](12-securite-et-confidentialite.md)).
- **Métriques** (Micrometer/Actuator) : latence totale, durée de recherche, durée de génération, taux de « non trouvé », erreurs/quotas Gemini, jobs d'ingestion (durée, pages en échec), requêtes limitées (`429`).
- **Alertes** minimales : indisponibilité de `/actuator/health`, taux d'erreurs Gemini élevé, échec d'ingestion planifiée, disque base > 80 %.

## 8. Checklist de mise en production

- [ ] CI verte sur `main`, golden set sans régression
- [ ] Licences/CGU des sources vérifiées et consignées (`docs/sources.md`)
- [ ] Rate limiting, CORS et clé admin configurés
- [ ] Mention d'information sur l'usage de Gemini visible dans l'interface
- [ ] Sauvegarde et restauration testées
- [ ] Alertes actives, tableau de bord de base
- [ ] Plafond de dépense/quota Gemini configuré
