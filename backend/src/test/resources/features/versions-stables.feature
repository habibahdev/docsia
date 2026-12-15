# language: fr
Fonctionnalité: Reconnaissance des versions stables

Plan du scénario: Classer un numéro de version
    Quand je vérifie le numéro de version "<version>"
    Alors la version est considérée comme "<résultat>"

    Exemples:
      | version        | résultat   |
      | 21             | stable     |
      | 4.1            | stable     |
      | 4.1.3          | stable     |
      | 4.10           | stable     |
      | 4.1.0-RC1      | non stable |
      | 4.2.0-M2       | non stable |
      | 4.1.0-SNAPSHOT | non stable |
      | 26-ea          | non stable |
      | 4.1.x          | non stable |
      | abc            | non stable |
      |                | non stable |

Scénario: Une version stable peut être enregistrée
Quand je tente d'enregistrer la version "4.1" de "spring-boot"
Alors l'enregistrement est accepté

Scénario: Une version non stable ne peut pas être enregistrée
Quand je tente d'enregistrer la version "4.2.0-M2" de "spring-boot"
Alors l'enregistrement est refusé