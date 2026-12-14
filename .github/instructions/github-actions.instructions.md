---
applyTo: ".github/workflows/**/*.yml"
---
# Revue des workflows GitHub Actions

- Permissions minimales déclarées (permissions:) ; jamais write-all.
- Actions épinglées sur une version majeure stable ; actions non officielles épinglées sur un SHA de commit.
- Aucun secret affiché dans les logs ; aucun secret exposé aux PR de forks ; pas de pull_request_target qui exécute du code de la PR.
- Pas d'interpolation directe de données non fiables (titre de PR, nom de branche) dans un script shell : passer par une variable d'environnement.
- Chaque job a un timeout-minutes ; concurrency avec cancel-in-progress pour les builds de PR.
- Filtres paths cohérents avec les checks obligatoires de la protection de main.
- Les jobs qui appellent Gemini réel ne bloquent jamais une PR et utilisent une clé au quota plafonné.
- Les noms de jobs correspondent aux checks requis (build-and-test, conventional-title, analyze).
- Ne jamais référencer secrets.* dans un if : passer par un indicateur (sortie d'étape) ou une variable d'environnement de job ; limiter l'exposition d'un secret aux étapes qui en ont besoin.
