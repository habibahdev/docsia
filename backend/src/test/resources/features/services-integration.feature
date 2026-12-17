# language: fr
@wip @integration
Fonctionnalité: Règles des services vérifiées avec la base

  Scénario: La dernière version stable change après une ingestion
    Soit la technologie "spring-boot" avec la version "4.0" prête et marquée dernière stable
    Quand la version "4.1" devient prête et que la dernière stable est recalculée
    Alors la dernière stable de "spring-boot" est "4.1"
    Et une seule version est marquée dernière stable pour "spring-boot"

  Scénario: Recalculer la dernière stable est idempotent
    Soit la technologie "spring-boot" avec la version "4.1" prête et marquée dernière stable
    Quand la dernière stable est recalculée deux fois
    Alors la dernière stable de "spring-boot" est "4.1"

  Scénario: Le mode Auto propose la dernière stable de chaque technologie
    Soit les technologies avec leurs versions prêtes
      | technologie | versions |
      | java-se     | 17, 21   |
      | spring-boot | 3.5, 4.1 |
    Quand je résous la portée sans technologie
    Alors la portée contient "java-se" en version "21" et "spring-boot" en version "4.1"

  Scénario: Une technologie désactivée est refusée
    Soit la technologie "spring-security" désactivée
    Quand je résous la portée de "spring-security"
    Alors la résolution est refusée avec le motif "technology-not-found"

  Scénario: Une conversation expirée est introuvable
    Soit une conversation expirée
    Quand je rouvre cette conversation
    Alors la réponse est refusée avec le motif "conversation-not-found"

  Scénario: La purge supprime les conversations expirées et leurs messages
    Soit une conversation expirée avec 3 messages et une conversation active avec 2 messages
    Quand la purge s'exécute
    Alors seule la conversation active subsiste avec ses 2 messages

  Scénario: Supprimer deux fois une conversation ne produit pas d'erreur
    Soit une conversation active
    Quand je la supprime deux fois
    Alors aucune erreur n'est signalée

  Scénario: Le contexte ne contient que les derniers messages, dans l'ordre
    Soit une conversation de 15 messages
    Quand je charge son contexte avec une fenêtre de 10 messages
    Alors le contexte contient les 10 derniers messages du plus ancien au plus récent

  Scénario: Le résumé est demandé au-delà du seuil
    Soit une conversation de 13 messages
    Quand je charge son contexte avec un seuil de résumé de 12 messages
    Alors un résumé est demandé