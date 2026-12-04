## ADDED Requirements

### Requirement: Recherche et filtre des opérations du mois

La PWA SHALL permettre de rechercher les opérations du mois (libellé, catégorie, montant, personne) et de les filtrer par catégorie, en affichant le nombre et le total des opérations retenues.

#### Scenario: Recherche par montant

- **WHEN** un membre tape « 29,99 » dans la recherche
- **THEN** seules les opérations de 29,99 € restent affichées, avec leur nombre et leur total

#### Scenario: Filtre par catégorie

- **WHEN** un membre choisit la catégorie Courses dans le filtre des opérations
- **THEN** la liste ne montre que les opérations de Courses, jusqu'à ce qu'il retire le filtre
