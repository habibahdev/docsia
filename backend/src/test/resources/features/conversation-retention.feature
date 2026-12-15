# language: fr
Fonctionnalité: Conversations anonymes
Contexte:
Soit une durée de rétention de 30 jours

Scénario: Une conversation expire après 30 jours d'inactivité
Soit une conversation démarrée le "2026-12-01T10:00:00Z"
Alors la conversation est active le "2026-12-30T10:00:00Z"
Et la conversation est expirée le "2026-12-31T10:00:01Z"

Scénario: Une nouvelle activité prolonge la conversation
Soit une conversation démarrée le "2026-12-01T10:00:00Z"
Quand le visiteur pose une question le "2026-12-20T10:00:00Z"
Alors la conversation est active le "2027-01-10T10:00:00Z"
Et la conversation est expirée le "2027-01-19T10:00:01Z"

Scénario: Chaque conversation a un identifiant unique
Quand je démarre deux conversations
Alors leurs identifiants sont différents

Scénario: La portée choisie est mémorisée
Soit une conversation démarrée le "2026-12-01T10:00:00Z"
Quand le visiteur choisit "spring-boot" en version "4.0"
Alors la conversation mémorise "spring-boot" en version "4.0"

Scénario: Une version sans technologie est refusée
Soit une conversation démarrée le "2026-12-01T10:00:00Z"
Quand le visiteur choisit la version "4.0" sans technologie
Alors le choix est refusé avec le motif "version-requires-technology"