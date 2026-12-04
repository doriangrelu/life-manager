## ADDED Requirements

### Requirement: Niveau de confiance à l'import

Le système SHALL indiquer pour chaque opération à importer le niveau de confiance de la catégorie proposée (sûre, probable, à vérifier, à classer), permettre de n'afficher que les opérations à vérifier, et proposer d'appliquer un changement de catégorie à toutes les opérations du même commerçant.

#### Scenario: Filtre à vérifier

- **WHEN** un membre choisit le filtre « À vérifier »
- **THEN** seules les opérations proposées avec le niveau « à vérifier » restent affichées

#### Scenario: Choix appliqué au commerçant

- **WHEN** un membre change la catégorie d'une opération Picard et que 4 autres opérations Picard sont dans le relevé
- **THEN** la PWA propose d'appliquer la même catégorie aux 4 autres

#### Scenario: Proposition à vérifier gardée

- **WHEN** une opération est importée avec une proposition « à vérifier » sans changement
- **THEN** elle apparaît ensuite dans les opérations à classer pour confirmation
