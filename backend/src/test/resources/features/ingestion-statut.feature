# language: fr
Fonctionnalité: Statut d'une ingestion

Plan du scénario: Statut du job et de la version selon le taux de réussite
Soit un job d'ingestion de "spring-boot" version "4.1"
Quand il se termine avec <ingérées> pages ingérées, <inchangées> pages inchangées et <échecs> pages en échec
Alors le statut du job est "<statut job>"
Et la version passe au statut "<statut version>"

Exemples:
      | ingérées | inchangées | échecs | statut job | statut version |
      | 100      | 0          | 0      | SUCCEEDED  | READY          |
      | 10       | 90         | 0      | SUCCEEDED  | READY          |
      | 96       | 0          | 4      | PARTIAL    | READY          |
      | 90       | 0          | 10     | PARTIAL    | DEGRADED       |
      | 0        | 0          | 50     | FAILED     | DEGRADED       |
      | 0        | 0          | 0      | FAILED     | DEGRADED       |

Scénario: Un arrêt anormal rend le job en échec
Soit un job d'ingestion de "spring-boot" version "4.1"
Quand il est interrompu avec le message "quota Gemini épuisé"
Alors le statut du job est "FAILED"