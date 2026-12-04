## ADDED Requirements

### Requirement: Classement des opérations importées par commerçant

Le système SHALL regrouper par commerçant les dépenses importées restées en « Autre », et permettre de toutes les reclasser d'un seul choix, qui devient la règle des imports suivants.

#### Scenario: Reclassement d'un commerçant

- **WHEN** 38 dépenses importées du commerçant « NYX*LIGLOODA » sont en « Autre » et qu'un membre choisit Loisirs
- **THEN** les 38 dépenses passent en Loisirs et le prochain import propose Loisirs pour ce commerçant

#### Scenario: Laisser en Autre

- **WHEN** un membre choisit « Laisser en Autre » pour les prélèvements PayPal
- **THEN** ce commerçant ne revient plus dans les opérations à classer

#### Scenario: Autre foyer

- **WHEN** un utilisateur consulte ou reclasse les opérations d'un foyer dont il n'est pas membre
- **THEN** l'API répond `404 Not Found`
