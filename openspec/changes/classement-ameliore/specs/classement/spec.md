## ADDED Requirements

### Requirement: Connaissances de départ

Le système SHALL reconnaître, sans apprentissage préalable, les grandes enseignes et organismes de son dictionnaire intégré (énergie, assurances, télécoms, supermarchés, carburant, transports, santé, impôts, banque…) et proposer la catégorie du foyer qui correspond à leur famille, avec le niveau « probable ».

#### Scenario: EDF

- **WHEN** une opération EDF est à classer et que le foyer a une catégorie Logement mais pas Énergie
- **THEN** le système propose Logement

#### Scenario: Famille sans catégorie

- **WHEN** des opérations GMF sont à classer et que le foyer n'a pas de catégorie Assurances
- **THEN** rien n'est proposé d'office, et la création de la catégorie « Assurances » est suggérée

#### Scenario: Mot générique

- **WHEN** une opération « PHARMACIE DE LA GARE » arrive, sans règle ni apprentissage pour elle
- **THEN** le système propose Santé avec le niveau « à vérifier », jamais « sûre »

### Requirement: Nouvelle catégorie depuis un commerçant à classer

Le système SHALL permettre de créer une catégorie au moment de classer un commerçant : ses opérations y sont rangées et la règle est apprise.

#### Scenario: Assurances créée depuis GMF

- **WHEN** un membre choisit « + Nouvelle catégorie… » pour GMF et valide « Assurances »
- **THEN** la catégorie Assurances existe, les opérations GMF y sont rangées et les prochains imports la proposent
