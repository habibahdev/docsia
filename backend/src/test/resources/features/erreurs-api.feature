# language: fr
Fonctionnalité: Erreurs de l'API
  Chaque erreur métier correspond à un statut HTTP et à un type d'erreur stable (RFC 9457).
  Une erreur inattendue ne divulgue jamais de détail interne.

  Plan du scénario: Correspondance entre erreur métier et statut HTTP
    Quand l'erreur métier "<code>" est levée
    Alors le statut HTTP est <statut>
    Et le type de l'erreur est "urn:docsia:error:<code>"

    Exemples:
      | code                        | statut |
      | technology-not-found        | 404    |
      | conversation-not-found      | 404    |
      | version-not-available       | 422    |
      | version-requires-technology | 422    |
      | no-version-available        | 422    |

  Scénario: Une version indisponible indique les versions disponibles
    Quand l'erreur métier "version-not-available" est levée
    Alors l'erreur expose les versions disponibles "4.1, 4.0"

  Scénario: Une erreur inattendue ne divulgue aucun détail
    Quand une erreur inattendue est levée avec le message "mot de passe en clair"
    Alors le statut HTTP est 500
    Et le type de l'erreur est "urn:docsia:error:internal"
    Et le détail de l'erreur ne contient pas "mot de passe"