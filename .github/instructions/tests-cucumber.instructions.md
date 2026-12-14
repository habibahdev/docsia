---
applyTo: "backend/src/test/**"
---
# Revue des tests

## Règles métier et Cucumber
- Une règle métier ajoutée ou modifiée dans le domaine doit être couverte par un scénario (backend/src/test/resources/features), écrit en français, décrivant un comportement observable.
- Un scénario @wip décrit une règle pas encore implémentée : signale-le s'il n'est lié à aucune carte ou s'il est retiré sans que la règle soit codée.
- Valeurs de statut et codes d'erreur identiques à ceux du code et de l'API (READY, version-not-available, etc.).
- Dans le texte des étapes, évite parenthèses, barre oblique et accolades (sens spécial dans les expressions Cucumber).
- Pas de logique dans les steps : ils appellent le domaine puis vérifient le résultat. Une classe de steps par feature ; pas d'état statique partagé.

## Qualité des tests
- Temps fixes (Instant.parse) : jamais Instant.now() ni Thread.sleep.
- Aucun appel réel à Gemini, ni à un site de documentation, ni à Internet : utiliser les faux ChatGateway/EmbeddingGateway ou WireMock.
- Un test = un comportement ; pas de dépendance à l'ordre d'exécution.
- Nommage : NomClasseTest (unitaire), NomClasseIT (intégration), *Steps (Cucumber).
- Signale les assertions trop faibles (isNotNull seul, absence d'assertion) et les tests qui répliquent l'implémentation.
- Un bug corrigé doit s'accompagner d'un test de non-régression.
