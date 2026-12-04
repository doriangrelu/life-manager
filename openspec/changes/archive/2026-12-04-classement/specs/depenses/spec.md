## ADDED Requirements

### Requirement: Catégorie proposée à la saisie

La PWA SHALL proposer, sans l'imposer, une catégorie d'après le libellé tapé dans « Nouvelle dépense », quand le modèle du foyer est sûr ou confiant.

#### Scenario: Proposition acceptée

- **WHEN** un membre tape « Boulangerie » et que le foyer classe ses boulangeries en Courses
- **THEN** la pastille « Proposé : Courses » apparaît et un toucher choisit Courses

#### Scenario: Proposition ignorée

- **WHEN** le membre ne touche pas la pastille
- **THEN** la catégorie qu'il a choisie reste celle de la dépense
