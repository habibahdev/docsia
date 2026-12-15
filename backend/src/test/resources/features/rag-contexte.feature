# language: fr
@wip
Fonctionnalité: Questions complémentaires sans répéter le contexte
Scénario: Une question de suivi est reformulée en question autonome
Soit une conversation où le visiteur a demandé "Qu'est-ce l'injection de dépendances ?"
Quand le visiteur demande "Et avec Spring Boot ?"
Alors la question utilisée pour la recherche est "Comment fonctionne l'injection de dépendances avec Spring Boot ?"

Scénario: Sans extrait pertinent, aucune génération n'est lancée
Soit aucun extrait de documentation ne dépasse le seuil de similarité
Quand le visiteur pose une question
Alors la réponse indique que l'infirmation est introuvable dans la documentation
Et le modèle de langue n'est pas appelé

Scénario: La recherche reste dans ma version demandée
Soit des extraits indexés pour "spring-boot" en versions "3.5" et "4.1"
Quand le visiteur pose une question sur "spring-boot" en version "3.5"
Alors aucun extrait de la version "4.1" n'est utilisé

Scénario: Les conversations sont isolées
Soit deux conversations distinctes
Quand le visiteur de la première conversation pose une question
Alors la seconde conversation ne contient aucun de ses messages

Scénario: Les sources affichées sont celles réellement citées
Soit une réponse citant uniquement les extraits S1 et S3
Alors la liste des sources contient exactement S1 et S3

Scénario: Un seul job d'ingestion actif par technologie
Soit un job d'ingestion en cours pour "spring-boot"
Quand un administrateur demande une nouvelle ingestion pour "spring-boot"
Alors la demande est refusée avec le motif "ingestion-already-running"

Scénario: Rejouer une ingestion ne duplique rien
Soit une version ingérée avec 120 extraits
Quand l'ingestion est rejouée sans modification des pages
Alors la version contient toujours 120 extraits

Scénario: Trop de requêtes sont limitées
Soit une limite de 20 requêtes par minute
Quand un même visiteur envoie 21 questions en une minute
Alors la 21e reuête est refusée avec le motif "rate-limited"