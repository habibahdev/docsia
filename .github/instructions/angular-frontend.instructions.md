---
applyTo: "frontend/src/**/*.ts,frontend/src/**/*.html"
---
# Revue du frontend Angular

- TypeScript strict : pas de any sans justification ; types alignés sur les DTO de docs/04-api.md.
- Composants standalone avec ChangeDetectionStrategy.OnPush ; état local via signaux ; pas de logique métier dans les composants (services).
- Accès HTTP uniquement dans des services ; erreurs problem+json converties en messages lisibles.
- Flux SSE : lecture par fetch + ReadableStream avec AbortController (annulation à la navigation et à « nouvelle conversation ») ; pas d'EventSource (POST requis).
- Sécurité : jamais bypassSecurityTrust* sur du contenu généré ; le Markdown du modèle est assaini avant affichage ; pas d'innerHTML avec du contenu non assaini.
- Aucune clé, aucun secret côté frontend. L'identifiant de conversation est le seul état persisté (localStorage).
- Abonnements RxJS : désabonnement garanti (async pipe, takeUntilDestroyed) ; pas de subscribe imbriqué.
- Accessibilité : labels, navigation clavier, contrastes, zone de réponse annoncée aux lecteurs d'écran.
- Chaque composant ou service de logique non triviale a un test ; les tests ne dépendent ni du réseau ni du temps réel.
- Nommage selon le guide de style Angular ; pas de code mort ni de console.log.
