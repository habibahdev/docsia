---
applyTo: "backend/src/main/java/**/*.java"
---

# Revue du backend Java

## Architecture (docs/02-architecture.md)
- Packages par domaine : chat, conversation, rag, ai, ingestion, version, admin, config, common. Dépendances autorisées : chat vers rag/conversation/version ; rag vers ai/conversation/version ; ingestion vers ai/version ; common ne dépend de rien. Signale tout cycle ou dépendance interdite.
- Contrôleurs fins : validation, appel d'un service, DTO. Jamais d'entité JPA dans une réponse API. DTO = records Java.
- Logique métier dans le domaine (entité, VersionPolicy, VersionCatalog) ou les services ; jamais dans les contrôleurs ni les repositories.
- @Transactional sur les services uniquement. Injection par constructeur, champ final, pas de @Autowires sur un champ.

## Erreurs et temps
- Erreurs métier : exceptions héritant de DomainException avec un code stable, traduites par un seul @RestControllerAdvice en ProblemDetail. Jamais de stack trace envoyée au client.
- Pas de Instant.now() dans le domaine : passer un Instant ou injecter un Clock.
- Tout nouveau code de DomainException doit être ajouté à la table de GlobalExceptionHandler et au scénario erreurs-api.feature ; DomainException.details() sert à exposer des informations complémentaires sans que common ne dépende d'un domaine.`

## JPA
- Entités : constructeur protégé sans argument, fabriques métier, associations LAZY, equals/hashCode sur l'identifiant, enums en EnumType.STRING.
- ddl-auto est en validate : tout changement de colonne exige une migration Flyway, jamais une modification d'entité seule.

## Configuration et IA
- Configuration via @ConfigurationProperties (préfixe docsia), validée ; pas de @Value dispersés ni de valeur en dur.
- Le fournisseur IA n'est accessible que via ChatGateway et EmbeddingGateway (package ai). Aucun appel direct à Gemini ailleurs.
- RAG : toute recherche vectorielle filtre par technologie ET version ; un seuil de similarité non atteint court-circuite l'appel au modèle (réponse « non trouvé »).
- Appels externes (Gemini, sites de documentation) : timeout, retry avec backoff, limitation de débit, domaines en liste blanche.

## Divers
- Optional uniquement en valeur de retour ; ne renvoie jamais null pour une collection.
- Logs SLF4J paramétrés ; pas de System.out ni printStackTrace.
- Une exception métier attendue ne se traite pas par un catch générique de Exception.