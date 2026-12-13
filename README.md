# DocsIA

> Assistant conversationnel qui répond aux questions techniques **à partir de la documentation officielle** de Java et
> de son écosystème (Spring Boot, Spring Famework, ...), sans compte utilisateur.

---

## Pourquoi DocsIA ?

DocsIA est avant tout né d'un besoin personnel. En travaillant avec Java et son écosystème, j'ai souvent rencontré des
difficultés à trouver rapidement une information dans la documentation officielle. Je trouve notamment que la documentation
Java est parfois difficile à lire, peu intuitive et qu'il n'est pas toujours évident de savoir où chercher pour obtenir
une réponse précise.

J'ai donc souhaité créer un outil qui rende la consultation de la documentation technique plus simple, plus accessible
et plus pédagogique.

Contrairement aux assistants généralistes, qui peuvent inventer des API ou mélanger les versions, DocsIA s'appuie sur
une architecture **RAG** (*Retrieval-Augmented Generation*). Les réponses sont construites à partir d'extraits de
documentations officielles, avec des sources citées, afin de faciliter la vérification des informations et de limiter
les réponses incorrectes.

## Fonctionnalités

- Poser une question en langage naturel : *"Qu'est-ce que l'injection de dépendances ?"*
- Réponse structurée : **réponse claire → un ou deux exemples → explication → sources**
- **Questions complémentaires** sans répéter le contexte ("et avec Spring Boot ?")
- **Dernière version stable par défaut**, version précise au choix (versions stables uniquement)
- Réponse affichée en **streaming**
- **Aucun compte** : conversation anonyme identifiée par un UUID
- Si la documentation ne contient pas la réponse, DocsIA le dit au lieu d'inventer

## Exemple de réponse

````markdown
### Réponse
L'injection de dépendances consiste à fournir à un objet ses collaborateurs depuis l'extérieur (le conteneur Spring)
plutôt que de les laisser le créer lui-même. [Source]

### Exemple
```java
@Service
public class OrderService {
    private final PaymentGateway gateway;
    public OrderService(PaymentGateway gateway) { // injecté par le conteneur
        this.gateway = gateway;
    }
}
```

### Explication

Le constructeur déclare la dépendance ; Spring la fournit au moment de créer le bean. ...

### Sources

[Source] Spring Framework Reference - The IoC Container
````

## Stack technique

| Couche | Choix |
|---|---|
| Backend | Java 21, Spring Boot 4.1.3, Spring MVC, Spring Data JPA |
| IA | Spring AI 2.0.3 — Google Gemini (chat + embeddings) |
| Base de données | PostgreSQL + extension **pgvector** |
| Frontend | Angular, TypeScript  |
| Conteneurs | Docker, Docker Compose |
| CI/CD | GitHub Actions |

## Architecture en un coup d'œil

```mermaid
flowchart LR
    U[Visiteur] --> F[frontend]
    F --> |REST / SSE| B[Backend Spring Boot]
    B --> DB[(PostgreSQL + pgvector)]
    B --> G[Gemini API]
    I[Ingestion] --> S[Documentation officielle]
    I --> DB
    B --- I
```

Détails : [`Voir l'architecture`](docs/02-architecture.md)

## Structure du dépôt

```
docsia/
├── backend/             # API Spring Boot (RAG, conversation, ingestion)
├── frontend/            # Interface de chat
├── docs/                # Documentation du projet
├── docker-compose.yml   # Postgres+pgvector, backend, frontend
├── CONTRIBUTING.md
├── .gitignore
└── README.md
```

## Démarrage rapide

> Disponible une fois le socle implémenté (phase 1 de la feuille de route).

```bash
# renseigner GEMINI_API_KEY dans le fichier .env
docker compose up -d --build
# Backend  : http://localhost:8080
# Frontend : http://localhost:4200
```

Configuration complète : [`Voir la configuration`](docs/09-configuration.md)

## Documentation

| # | Document | Contenu |
|---|---|---|
| 01 | [Cahier des charges](docs/01-cahier-des-charges.md) | Objectifs, périmètre, exigences, user stories, risques |
| 02 | [Architecture](docs/02-architecture.md) | Composants, flux, découpage en packages |
| 03 | [Modèle de données](docs/03-modele-de-donnees.md) | Tables, schéma SQL, index, rétention |
| 04 | [API REST](docs/04-api.md) | Endpoints, SSE, erreurs |
| 05 | [Ingestion](docs/05-ingestion-documentation.md) | Sources officielles, pipeline, versions stables |
| 06 | [RAG et prompts](docs/06-rag-et-prompts.md) | Flux de réponse, prompts, évaluation |
| 07 | [Stratégie de tests](docs/07-strategie-de-tests.md) | Pyramide de tests, outils, seuils |
| 08 | [CI/CD et déploiement](docs/08-ci-cd-et-deploiement.md) | Pipelines, environnements, release |
| 09 | [Configuration](docs/09-configuration.md) | Variables, `application.yml`, Docker Compose |
| 10 | [Conventions](docs/10-conventions-et-contribution.md) | Git, commits, étiquettes, Definition of Done |
| 11 | [Décisions techniques](docs/11-decisions-techniques.md) | ADR |
| 12 | [Sécurité et confidentialité](docs/12-securite-et-confidentialite.md) | Menaces, RGPD, mesures |

## Feuille de route

| Phase | Objectif |
|---|---|
| 0 | Conception et documentation *(en cours)* |
| 1 | Socle : config, Docker, migrations, modèle de données |
| 2 | Ingestion de la documentation officielle |
| 3 | Moteur RAG + conversation avec contexte |
| 4 | API REST + streaming |
| 5 | Frontend |
| 6 | Tests transverses, CI/CD, qualité |
| 7 | Déploiement |

## Contribution

Voir [CONTRIBUTING](CONTRIBUTING.md)

## Licence

À définir.