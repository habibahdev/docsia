# Instruction de revue - DocsIA

DocsIA : assistant RAG qui répond à partir de la documentation officielle de Java/Spring.
Backend Java 21, Spring Boot 4.1, Spring AI 2.0, PostgreSQL + pgvector ; frontend Angular.
Architecture et décisions : docs/02-architecture.md et docs/11-decisions-techniques.md.

## Comment réviser
- Écris en français, de façon concise : cite la règle enfreinte, explique le risque, propose une correction.
- Priorité : 1) sécurité et exactitude, 2) règles métier, 3) conception (SOLID, DRY, Clean Code), 4) lisibilité.
- Ne commente pas le formatage ni les imports (gérés par Spotless).
- Signale uniquement des problèmes réels, situés dans le diff. Pas de remarque générique ni cosmétique.
- Si tu n'es pas sûr, dis-le explicitement au lieu d'affirmer.

## Ne rien inventer (règle n°1)
- N'affirme jamais l'existence d'une API, classe, annotation, propriété de configuration, dépendance ou version sans certitude. En cas de doute : "à vérifier dans la documentation officielle". Ne propose pas de nom "plausible".
- Signale toute propriété Spring, tout artefact Maven ou toute classe Spring AI / Spring Boot que tu ne peux pas confirmer pour Spring Boot 4.1 et Spring AI 2.0.
- Signale toute URL, version, chiffre ou affirmation technique non sourcé (code, prompts, documentation).
- Code RAG : la réponse est construite par le backend, jamais par le modèle.

## Conception
- SOLID : une classe = une responsabilité ; dépendre d'abstractions (ChatGateway, EmbeddingGateway) ; pas de if/switch sur un type quand le polymorphisme suffit ; interfaces petites et ciblées.
- DRY : signale la logique dupliquée (3 lignes similaires ou plus) et toute règle métier répétée ; une règle métier vit à un seul endroit (le domaine).
- Clean Code : noms explicites ; méthodes courtes (environ 30 lignes max) ; 3 paramètres max ; pas de nombre magique (constante ou propriété docsia.*) ; pas de code mort ni de commentaire qui répète le code : pas de catch vide ni d'exception avalée.
- KISS / YAGNI : signale toute abstraction ou fonctionnalité non demandée.

## Sécurité et confidentialité (à signaler en priorité)
- Aucun secret (clé Gemini, mot de passe, X-Admin-Key) dans le code, les logs ou les fichiers versionnés.
- Ne pas journaliser le contenu des questions/réponses ni un conversationId complet en production.
- Entrées validées (Bean Validation) ; requêtes paramétrées ; jamais de HTML brut généré à partir du Markdown du modèle.

## Tests et processus
- Toute règle métier nouvelle ou modifiée doit avoir un scénario Cucumber (backend/src/test/resources/features).
- Pas d'appel réel à Gemini ni à un site externe dans les tests automatiques.
- Titre de PR et commits au format Conventional Commits ; la documentation concernée est mise à jour dans la même PR.
