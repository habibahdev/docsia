# 08 — CI/CD, revue de code et déploiement

## 1. Vue d'ensemble

```mermaid
flowchart LR
    DEV[Branche feat/…] --> PR[Pull Request]
PR --> T[pr-title<br/>Conventional Commits]
PR --> B[backend-ci<br/>format + tests + Cucumber]
PR --> R[Copilot code review<br/>règles du dépôt]
T --> M{Checks verts<br/>+ revue humaine}
B --> M
R -.->|commentaires à traiter| M
M --> MAIN[merge squash sur main]
MAIN --> D[images Docker + déploiement]
```

Principe : **deux barrières automatiques bloquantes** (titre, build/tests), **une revue Copilot consultative** et **une décision humaine** pour fusionner.

## 2. Workflows

Fichiers dans `.github/workflows/`.

| Fichier | Déclencheur | Contenu | Bloquant | Statut |
|---|---|---|---|---|
| `backend-ci.yml` | PR et push sur `main`, si `backend/**` change | Java 21, cache Maven, `spotless:check`, `mvn verify` (tests + **scénarios Cucumber** + couverture JaCoCo), analyse **SonarQube Cloud** avec attente du Quality Gate, résumé et artefacts de rapports | oui (`build-and-test`) | ✅ fourni |
| `pr-title.yml` | PR (ouverture, édition, push) | Titre au format Conventional Commits | oui (`conventional-title`) | ✅ fourni |
| `frontend-ci.yml` | PR et push, si `frontend/**` change | `npm ci`, `ng lint`, `ng test` (sans interface), `ng build` en production | oui | ⏳ phase 5 |
| `docker-build.yml` | Push sur `main` et tags `v*` | Build des images, scan de vulnérabilités, publication sur GHCR | non | ⏳ phase 6 |
| `rag-eval.yml` | Manuel + nocturne | Golden set avec Gemini réel (secret), rapport en artefact | non | ⏳ phase 3 |
| `deploy-staging.yml` | Push sur `main` (CI verte) | Déploiement automatique en staging | — | ⏳ phase 7 |
| `deploy-prod.yml` | Tag `v*` + approbation manuelle | Déploiement en production | — | ⏳ phase 7 |
| `.github/dependabot.yml` | Hebdomadaire | Mises à jour Maven, GitHub Actions, Docker (npm à ajouter avec le frontend) | non | ✅ fourni |

Règles communes :
- **Permissions minimales** déclarées dans chaque workflow (`permissions:`).
- Actions tierces **épinglées** : dernière version majeure stable vérifiée à l'écriture ; pour les actions non officielles, épingler sur un SHA de commit.
- Les secrets ne sont jamais exposés aux PR provenant de forks ; aucun secret n'est affiché dans les logs.
- Jobs backend et frontend **indépendants** et parallèles ; filtres de chemins pour éviter les builds inutiles.
- Un `timeout-minutes` par job pour éviter les exécutions bloquées.
- Le job `rag-eval` (Gemini réel) utilise une clé dédiée au quota plafonné et **ne bloque jamais** une PR.

### 2.1 `backend-ci.yml`

```yaml
name: backend-ci

on:
  pull_request:
    paths:
      - "backend/**"
      - ".github/workflows/backend-ci.yml"
  push:
    branches: [main]
    paths:
      - "backend/**"
      - ".github/workflows/backend-ci.yml"

permissions:
  contents: read
  pull-requests: read

concurrency:
  group: backend-ci-${{ github.ref }}
  cancel-in-progress: true

jobs:
  build-and-test:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    env:
      SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
    defaults:
      run:
        working-directory: backend
    steps:
      - uses: actions/checkout@v4
        with:
          fetch-depth: 0   # historique complet : nécessaire à Sonar pour détecter le code nouveau

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "21"
          cache: maven

      - name: Vérifier le format
        run: mvn -B -q spotless:check

      - name: Build, tests unitaires et scénarios Cucumber
        run: mvn -B verify

      - name: Résumé des scénarios Cucumber
        if: always()
        run: |
          {
            echo "## Scénarios Cucumber"
            if [ -f target/cucumber-reports/cucumber.xml ]; then
              tests=$(grep -o 'tests="[0-9]*"' target/cucumber-reports/cucumber.xml | head -1 | grep -o '[0-9]*')
              failures=$(grep -o 'failures="[0-9]*"' target/cucumber-reports/cucumber.xml | head -1 | grep -o '[0-9]*')
              skipped=$(grep -o 'skipped="[0-9]*"' target/cucumber-reports/cucumber.xml | head -1 | grep -o '[0-9]*')
              echo "- Scénarios exécutés : ${tests:-0}"
              echo "- Échecs : ${failures:-0}"
              echo "- Ignorés : ${skipped:-0}"
            else
              echo "Aucun rapport Cucumber trouvé."
            fi
          } >> "$GITHUB_STEP_SUMMARY"

      - name: Vérifier la présence du token Sonar
        id: sonar
        env:
          SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
        run: |
          if [ -n "$SONAR_TOKEN" ]; then
            echo "enabled=true" >> "$GITHUB_OUTPUT"
          else
            echo "enabled=false" >> "$GITHUB_OUTPUT"
          fi

      - name: Cache SonarQube
        if: steps.sonar.outputs.enabled == 'true'
        uses: actions/cache@v4
        with:
          path: ~/.sonar/cache
          key: sonar-${{ runner.os }}
          restore-keys: sonar-${{ runner.os }}

      # Ignoré quand le secret est absent (PR de forks, PR Dependabot)
      - name: Analyse SonarQube et Quality Gate
        if: steps.sonar.outputs.enabled == 'true'
        env:
          SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
        run: >
          mvn -B
          org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar
          -Dsonar.qualitygate.wait=true

      - name: Publier les rapports Cucumber
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: cucumber-reports
          path: backend/target/cucumber-reports/
          if-no-files-found: warn

      - name: Publier les rapports de tests et de couverture
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: test-and-coverage-reports
          path: |
            backend/target/surefire-reports/
            backend/target/site/jacoco/
          if-no-files-found: warn
```

### 2.2 `pr-title.yml`

Le titre de la PR devient le message du commit *squash* : il doit suivre [10](10-conventions-et-contribution.md).

```yaml
name: pr-title

on:
  pull_request:
    types: [opened, edited, synchronize, reopened]

permissions:
  pull-requests: read

jobs:
  conventional-title:
    runs-on: ubuntu-latest
    timeout-minutes: 5
    steps:
      - uses: amannn/action-semantic-pull-request@v5
        env:
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
        with:
          types: |
            feat
            fix
            test
            ci
            docs
            refactor
            chore
          requireScope: false
```

### 2.3 `.github/dependabot.yml`

```yaml
version: 2
updates:
  - package-ecosystem: maven
    directory: /backend
    schedule:
      interval: weekly
    groups:
      spring:
        patterns:
          - "org.springframework*"
    open-pull-requests-limit: 5
    commit-message:
      prefix: "chore(deps)"

  - package-ecosystem: github-actions
    directory: /
    schedule:
      interval: weekly
    commit-message:
      prefix: "ci(deps)"

  - package-ecosystem: docker
    directory: /backend
    schedule:
      interval: weekly
    commit-message:
      prefix: "chore(deps)"

  # À activer avec le projet Angular :
  # - package-ecosystem: npm
  #   directory: /frontend
  #   schedule:
  #     interval: weekly
  #   commit-message:
  #     prefix: "chore(deps)"
```

Les montées de version de **Spring Boot** et de **Spring AI** sont à traiter ensemble et à la main (le BOM Spring AI doit rester compatible avec la version de Spring Boot) : ne pas fusionner automatiquement.

### 2.4 Qualité du code (SonarQube Cloud)

- L'analyse tourne dans `backend-ci` après `mvn verify` : elle réutilise classes, tests et couverture JaCoCo, sans relancer les tests.
- `-Dsonar.qualitygate.wait=true` : le job échoue si le **Quality Gate** n'est pas respecté (gate « Sonar way » : couverture et duplication du **code nouveau**, aucun nouveau bug ni nouvelle faille). Le check `build-and-test` bloque alors le merge.
- Secret requis : `SONAR_TOKEN`. Sans lui (PR de forks, PR Dependabot), l'étape est ignorée : le check reste vert, mais l'analyse n'a pas eu lieu.
- « Automatic Analysis » est **désactivée** côté Sonar (incompatible avec l'analyse CI).
- Les exclusions de couverture sont dans le `pom.xml` (`sonar.coverage.exclusions`).
- Sonar complète Copilot et la revue humaine : il détecte bugs, failles, duplication et code smells ; il ne vérifie pas les règles métier (Cucumber) ni les choix d'architecture.
- Le secret n'est jamais lu dans un if (GitHub l'interdit) : une étape publie un indicateur (steps.sonar.outputs.enabled) et le token n'est exposé qu'aux étapes qui en ont besoin, pas à mvn verify

## 3. Revue de code GitHub Copilot

### 3.1 Principe et limites
- Copilot relit la PR et pose des **commentaires** en s'appuyant sur les **instructions du dépôt**. Il ne remplace pas la revue humaine : ses commentaires sont de type « Commenter », ne comptent pas comme approbation et **ne bloquent pas** le merge.
- Nécessite une offre Copilot incluant la revue de code pour le compte ou l'organisation.
- Il peut se tromper, y compris sur des API qui n'existent pas. Chaque commentaire est **vérifié** avant d'être appliqué (règle « ne rien inventer » valable pour la revue elle-même).
- Les fichiers d'instructions sont lus de façon limitée (à ma connaissance, les **4 000 premiers caractères** de chaque fichier — à confirmer dans la documentation GitHub) : chaque fichier reste court, règles les plus importantes en tête.

### 3.2 Fichiers d'instructions

| Fichier | S'applique à | Contenu |
|---|---|---|
| `.github/copilot-instructions.md` | Tout le dépôt | Façon de réviser, **ne rien inventer**, SOLID/DRY/Clean Code, sécurité, tests, processus |
| `.github/instructions/java-backend.instructions.md` | `backend/src/main/java/**` | Architecture par domaine, couches, JPA, transactions, erreurs, RAG, appels externes |
| `.github/instructions/tests-cucumber.instructions.md` | `backend/src/test/**` | Règles métier ↔ scénarios, `@wip`, temps fixes, pas d'appel externe |
| `.github/instructions/sql-migrations.instructions.md` | `backend/src/main/resources/db/migration/**` | Flyway : migrations immuables, cohérence des dimensions, contraintes |
| `.github/instructions/angular-frontend.instructions.md` | `frontend/src/**` | Angular strict, signaux, flux SSE, assainissement |
| `.github/instructions/docs.instructions.md` | `docs/**`, `README.md` | Exactitude, pas d'URL ni de chiffre inventés, cohérence avec les ADR |
| `.github/instructions/github-actions.instructions.md` | `.github/workflows/**` | Permissions minimales, épinglage, secrets, timeouts |

Ces règles **traduisent les documents du projet** : [02](02-architecture.md) (architecture), [07](07-strategie-de-tests.md) (tests), [10](10-conventions-et-contribution.md) (conventions), [11](11-decisions-techniques.md) (ADR), [12](12-securite-et-confidentialite.md) (sécurité). Quand un de ces documents change, le fichier d'instructions correspondant est mis à jour dans la même PR.

### 3.3 Activation (une seule fois)
1. Vérifier que Copilot (revue de code) est disponible pour le compte/l'organisation.
2. Dépôt → *Settings* → *Rules* → *Rulesets* → ruleset de `main` → activer **« Automatically request Copilot code review »** ; cocher la revue des **nouveaux push** (et, si souhaité, des PR en brouillon). Les libellés exacts peuvent varier selon l'interface.
3. Alternative manuelle : sur une PR, ajouter *Copilot* dans les relecteurs.

### 3.4 Processus de traitement
Pour chaque commentaire Copilot :
1. **Vérifier** : le problème est-il réel ? La correction proposée existe-t-elle dans notre version de Spring Boot / Spring AI / Angular ?
2. **Corriger** si fondé ; **répondre en une phrase** si on refuse (« voulu : voir ADR-005 ») ; marquer la conversation comme résolue.
3. Un commentaire **faux ou répétitif** alimente l'amélioration des instructions (ajouter une exception ou préciser la règle), pas un contournement ponctuel.
4. La décision de fusionner reste humaine, après CI verte.

### 3.5 Valider les instructions (PR « canari »)
Après la mise en place, ouvrir une PR jetable contenant volontairement :
- un contrôleur qui renvoie une entité JPA ;
- un `Instant.now()` dans le domaine ;
- une propriété `spring.ai.…` inventée ;
- une migration V1 modifiée ;
- une règle métier sans scénario Cucumber.

Copilot doit signaler chacun. Sinon, reformuler la règle de façon plus concrète et plus courte. Refaire ce test après toute modification importante des instructions et chaque trimestre.

## 4. Protection de `main` (ruleset)

| Réglage | Valeur |
|---|---|
| Pull request obligatoire | oui |
| Approbations requises | 1 (ou 0 en développement solo, avec auto-revue assumée) — la revue Copilot **ne compte pas** |
| Checks obligatoires | `build-and-test`, `conventional-title` (+ `frontend-ci` quand il existera) |
| Branches à jour avant merge | oui |
| Conversations résolues | obligatoire avant merge |
| Historique linéaire / squash merge | oui |
| Force push et suppression de `main` | interdits |
| Revue Copilot automatique | activée ([§3.3](#33-activation-une-seule-fois)) |

## 5. Versionnement et releases

- **SemVer** : `MAJEUR.MINEUR.CORRECTIF`. Avant `1.0.0`, les ruptures sont possibles en mineur.
- Release = tag Git `vX.Y.Z` sur `main` → images taguées `X.Y.Z` et `latest` (GHCR) → déploiement production après approbation.
- `CHANGELOG.md` tenu depuis les commits conventionnels.
- Le `pom.xml` passe de `0.0.1-SNAPSHOT` à la version de release au moment du tag.

## 6. Environnements

| Environnement | Usage | Particularités |
|---|---|---|
| `local` | Développement | `docker compose`, Swagger UI actif, ingestion limitée à un petit corpus |
| `ci` | Tests | Testcontainers, faux Gemini, scénarios Cucumber |
| `staging` | Validation avant production | Données réelles réduites, clé Gemini dédiée |
| `prod` | Public | Swagger désactivé, CORS restreint, admin protégé, logs JSON |

## 7. Images Docker

- **Backend** : build multi-stage (Maven → JRE 21), utilisateur non-root, `HEALTHCHECK` sur `/actuator/health/readiness`, JVM réglée pour les conteneurs (`-XX:MaxRAMPercentage`).
- **Frontend** : build multi-stage (Node → `ng build` en production → Nginx) ; repli sur `index.html` pour le routage Angular et en-têtes de sécurité.
- **Base** : image officielle pgvector, version majeure de PostgreSQL figée (`pg17`), jamais `latest`.
- Tags immuables par version ; scan de vulnérabilités avant publication.

## 8. Hébergement

Décision ouverte ([ADR-014](11-decisions-techniques.md)). Contraintes quel que soit le choix :
- Docker Compose ou équivalent, volume persistant pour PostgreSQL ;
- TLS via reverse proxy (Caddy, Traefik ou Nginx) ;
- sortie HTTPS vers l'API Gemini et les sites de documentation ;
- secrets fournis par l'environnement, pas par le dépôt.

Option de départ simple : un VPS + Docker Compose + reverse proxy Caddy (TLS automatique).

## 9. Sauvegardes et reprise

| Donnée | Stratégie |
|---|---|
| Conversations | `pg_dump` quotidien, rétention 7 jours (données peu critiques) |
| Extraits vectoriels | **Reconstructibles** par ré-ingestion ; sauvegarde optionnelle pour accélérer la reprise |
| Configuration | Versionnée (sans secrets) |
| Test de restauration | Une fois avant la mise en production, puis trimestriel |

## 10. Observabilité

- **Logs** JSON avec `requestId`, sans contenu des questions en production ([12](12-securite-et-confidentialite.md)).
- **Métriques** (Micrometer/Actuator) : latence totale, durée de recherche, durée de génération, taux de « non trouvé », erreurs/quotas Gemini, jobs d'ingestion (durée, pages en échec), requêtes limitées (`429`).
- **Alertes** minimales : indisponibilité de `/actuator/health`, taux d'erreurs Gemini élevé, échec d'ingestion planifiée, disque base > 80 %.

## 11. Checklist de mise en production

- [ ] CI verte sur `main`, scénarios Cucumber sans échec, golden set sans régression
- [ ] Alertes Dependabot traitées
- [ ] Revue Copilot active et instructions à jour
- [ ] Licences/CGU des sources vérifiées et consignées (`docs/sources.md`)
- [ ] Rate limiting, CORS et clé admin configurés
- [ ] Mention d'information sur l'usage de Gemini visible dans l'interface
- [ ] Sauvegarde et restauration testées
- [ ] Alertes actives, tableau de bord de base
- [ ] Plafond de dépense/quota Gemini configuré