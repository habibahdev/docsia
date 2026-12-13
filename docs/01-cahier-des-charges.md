# 01 — Cahier des charges

## 1. Contexte et objectif

DocsIA est un assistant conversationnel dédié à la documentation technique. Un visiteur pose une question (ex. *" Qu'est-ce que l'injection de dépendances ? "*) et obtient une réponse **claire, avec un ou deux exemples et une explication**, fondée **uniquement sur la documentation officielle**.


**Objectifs**

1. Fournir des réponses fiables et sourcées (zéro invention volontaire)
2. Permettre une conversation naturelle : les questions complémentaires conservent le contexte
3. Gérer les versions : dernière stable par défaut, version précise sur demande
4. Rester simple d'accès : aucun compte, aucune inscription

## 2. Périmètre

### Inclus (version 1)
- Java et son écosystème : Java SE, Spring Framework, Spring Boot (liste extensible, voir [05](05-ingestion-documentation.md)).
- Documentation officielle, **versions stables uniquement**
- Chat web avec streaming, sources citées, choix technologique/version
- Administration de l'ingestion (déclenchement manuel + planification)

### Exclus (version 1)
- Compte utilisateur, authentification, profils, favoris
- Autres langages/frameworks (prévus pour plus tard)
- Versions en développement (snapshot, milestones, alpha/bêta)
- Sources non officiels (blogs, Stack Overflow, forums)
- Génération de projets ou de code complet : DocsIA explique, il ne remplace pas un IDE

## 3. Acteurs

| Acteur | Description |
|---|---|
| Visiteur | Utilise le chat, anonyme |
| Gemini | Service externe de génération et d'embeddings |
| Sources officielles | Sites de documentation Java/Spring |

## 4. Exigences fonctionnelles

| ID | Exigence | Priorité |
|---|---|---|
| EF-01 | Poser une question en langage naturel (français ou anglais) | Must |
| EF-02 | Réponse structurée : réponse claire, 1–2 exemples de code, explication | Must |
| EF-03 | Réponse fondée exclusivement sur la documentation officielle indexée, avec sources citées | Must |
| EF-04 | Si la documentation ne permet pas de répondre, le dire explicitement | Must |
| EF-05 | **Question complémentaire sans répéter le contexte** (impératif) | Must |
| EF-06 | Version par défaut = dernière version stable de la technologie | Must |
| EF-07 | Choisir une version stable spécifique, modifiable en cours de conversation | Must |
| EF-08 | Choisir une technologie, ou laisser le mode « Auto » | Must |
| EF-09 | Aucun compte : conversation anonyme identifiée par un UUID | Must |
| EF-10 | Démarrer une nouvelle conversation / supprimer la conversation courante | Must |
| EF-11 | Affichage de la réponse en streaming | Should |
| EF-12 | Détecter une question hors périmètre et répondre poliment | Must |
| EF-13 | Lister les technologies et versions disponibles | Must |
| EF-14 | Ingestion de la documentation : manuelle et planifiée, versions stables uniquement | Must |
| EF-15 | Rendu Markdown, coloration syntaxique Java, bouton « copier » | Should |
| EF-16 | Récupérer l'historique d'une conversation au rechargement de la page | Should |


## 5. Exigences non fonctionnelles

| ID | Catégorie | Exigence (cibles initiales, à ajuster après mesures) |
|---|---|---|
| ENF-01 | Performance | Premier jeton affiché en < 3 s (p95) ; réponse complète < 20 s |
| ENF-02 | Fiabilité des réponses | 100 % des réponses « répondues » citent ≥ 1 source ; taux d'hallucination mesuré par le jeu d'évaluation ([06](06-rag-et-prompts.md)) |
| ENF-03 | Disponibilité | Dégradation propre si Gemini est indisponible (message clair, pas d'erreur 500) |
| ENF-04 | Sécurité | Rate limiting, validation des entrées, secrets hors dépôt ([12](12-securite-et-confidentialite.md)) |
| ENF-05 | Confidentialité | Aucune donnée personnelle collectée ; information sur l'usage de Gemini |
| ENF-06 | Maintenabilité | Couverture ≥ 70 % sur les services ; code structuré par domaine |
| ENF-07 | Portabilité | Lancement complet via `docker compose up` |
| ENF-08 | Observabilité | Logs structurés, métriques Actuator (latence, erreurs Gemini, ingestion) |
| ENF-09 | Accessibilité | Navigation clavier, contrastes suffisants, niveau WCAG AA visé |
| ENF-10 | Coût | Plafonner les appels Gemini (limites par IP, taille de question, taille de contexte) |
| ENF-11 | Extensibilité | Ajouter une technologie = ajouter un adaptateur de source, sans modifier le moteur RAG |

## 6. Contraintes

- Backend : Java 21, Spring Boot 4.1.3, Spring AI 2.0.3.
- IA : Google Gemini (chat + embeddings) pour le moment, derrière une abstraction.
- Base : PostgreSQL + pgvector (vecteurs, métadonnées, conversations).
- Dépôt GitHub existant : `backend/`, `frontend/`, `docs/`, `docker-compose.yml`.
- Gestion de projet : Trello, étiquettes `CI`, `FIX-BUG`, `TESTS`, `FEAT`, `DOCS`, `REFACTOR`, `CHORE`.

## 7. User stories

| ID | En tant que… | Je veux… | Afin de… | Exigences |
|---|---|---|---|---|
| US-01 | visiteur | poser une question sur Java | comprendre un concept | EF-01, 02 |
| US-02 | visiteur | voir les sources officielles | vérifier la réponse | EF-03 |
| US-03 | visiteur | poser « et avec Spring Boot ? » sans tout répéter | gagner du temps | EF-05 |
| US-04 | visiteur | obtenir la dernière version par défaut | avoir une info à jour | EF-06 |
| US-05 | visiteur | choisir Spring Boot 3.x précisément | travailler sur mon projet existant | EF-07 |
| US-06 | visiteur | savoir quand la doc ne répond pas | ne pas être induit en erreur | EF-04 |
| US-07 | visiteur | recommencer une conversation | changer de sujet | EF-10 |
| US-08 | visiteur | voir la réponse s'écrire en direct | ne pas attendre | EF-11 |
| US-09 | admin | lancer l'ingestion d'une version | mettre la base à jour | EF-14 |
| US-10 | admin | que les nouvelles versions stables soient détectées | éviter la maintenance manuelle | EF-14 |

## 8. Critères d'acceptation du MVP

- [ ] Une question sur Java ou Spring Boot renvoie une réponse au format défini, avec ≥ 1 source.
- [ ] Une question complémentaire est correctement interprétée grâce à l'historique.
- [ ] Sans version précisée, la dernière version stable indexée est utilisée et affichée.
- [ ] Une version choisie filtre bien les extraits (aucun extrait d'une autre version).
- [ ] Une question hors périmètre ou sans extrait pertinent donne une réponse « non trouvé », sans appel inutile au LLM.
- [ ] Aucune version non stable n'est indexée.
- [ ] `docker compose up` suffit à démarrer l'ensemble.
- [ ] La CI (build + tests) est verte sur `main`.

## 9. Risques

| Risque | Impact | Mitigation |
|---|---|---|
| Licences / conditions d'utilisation des documentations | Juridique | Vérifier chaque source avant ingestion ; citer et lier la source ; ne pas republier le texte brut |
| Hallucinations | Confiance | Prompt strict, seuil de similarité, réponse « non trouvé », jeu d'évaluation |
| Quotas et coût Gemini | Disponibilité, budget | Rate limiting, limites de taille, retry/backoff, métriques |
| Mauvais découpage du code et des tableaux | Qualité | Chunking par sections, blocs de code insécables, tests dédiés |
| Évolution rapide de Spring AI 2.x | Maintenance | Abstraction du fournisseur IA, version figée par la BOM |
| Prompt injection via pages ou questions | Sécurité | Contexte traité comme donnée, délimiteurs, consignes défensives |
| Volume de documentation multi-versions | Stockage, coût d'embedding | Fenêtre de versions configurable, ingestion incrémentale par hash |
| Filtrage par métadonnées avec index HNSW | Rappel dégradé | Valider l'iterative scan de pgvector, ou partitionner |