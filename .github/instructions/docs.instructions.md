---
applyTo: "docs/**/*.md,README.md,CONTRIBUTING.md"
---
# Revue de la documentation

- Exactitude d'abord : signale toute affirmation technique, version, nom de propriété, URL ou chiffre qui n'est pas vérifiable ou qui contredit le code ou un ADR. Ne propose jamais de remplacement inventé ; demande une vérification dans la documentation officielle.
- Les points non vérifiés doivent être marqués « à vérifier » plutôt qu'affirmés.
- Cohérence : un changement de comportement, d'API, de schéma ou de configuration est reflété dans le document concerné (docs/03 données, 04 API, 09 configuration, 11 ADR). Signale les contradictions entre documents.
- Les décisions structurantes passent par un ADR ; on n'en réécrit pas l'historique, on en ajoute un qui remplace.
- Liens relatifs valides ; diagrammes en Mermaid ; blocs de code avec leur langage.
- Pas de secret, de clé ou de donnée personnelle dans les exemples.
- Style : français clair, phrases courtes, tableaux pour les listes de règles ; pas de promesse de fonctionnalité non planifiée.
