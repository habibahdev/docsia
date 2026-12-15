# language: fr
Fonctionnalité: Résolution de la version de documentation
Contexte:
Soit la technologie "spring-boot" avec les versions suivantes
      | version | statut   |
      | 3.5     | READY    |
      | 4.0     | READY    |
      | 4.1     | READY    |
      | 4.2     | DEGRADED |

Scénario: Sans version précisée, la dernière version stable disponible est utilisée
Quand je résous la version par défaut de "spring-boot"
Alors la version utilisée est "4.1"

Scénario: Une version précise est respectée
Quand je résous la version "3.5" de "spring-boot"
Alors la version utilisée est "3.5"

Scénario: Une version inexistante est refusée avec la liste des versions disponibles
Quand je résous la version "9.9" de "spring-boot"
Alors la résolution est refusée avec le motif "version-not-available"
Et les versions proposées sont "4.1, 4.0, 3.5"

Scénario: Une version incomplète n'est pas proposée
Quand je résous la version "4.2" de "spring-boot"
Alors la résolution est refusée avec le motif "version-not-available"

Scénario: Une version non stable est refusée
Quand je résous la version "4.2.0-RC1" de "spring-boot"
Alors la résolution est refusée avec le motif "version-not-available"

Scénario: Une version sans technologie est refusée
Quand je résous la version "4.1" sans technologie
Alors la résolution est refusée avec le motif "version-requires-technology"

Scénario: Les versions sont comparées numériquement
Soit la technologie "demo" avec les versions suivantes
      | version | statut |
      | 4.9     | READY  |
      | 4.10    | READY  |
      | 4.2     | READY  |
Quand je résous la version par défaut de "demo"
Alors la version utilisée est "4.10"

Scénario: Une technologie sans version prête
Soit la technologie "vide" avec les versions suivantes
      | version | statut  |
      | 1.0     | PENDING |
Quand je résous la version par défaut de "vide"
Alors la résolution est refusée avec le motif "no-version-available"