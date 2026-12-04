# classement Specification

## Purpose

Classer les dépenses du foyer en tout temps grâce à un petit modèle local qui apprend de ses réponses (règles par commerçant, mots des libellés), sans service extérieur, et suggérer des catégories.

## Requirements

### Requirement: Catégorie proposée par un modèle local qui apprend

Le système SHALL proposer une catégorie pour une dépense d'après les mots de son libellé, en apprenant de toutes les dépenses déjà classées du foyer, sans aucun service extérieur, avec un niveau de confiance : sûre (règle du commerçant), probable, à vérifier, ou à classer.

#### Scenario: Généralisation sur un mot

- **WHEN** le foyer a classé en Courses plusieurs dépenses « BOULANGERIE PAUL » et « BOULANGERIE DUPONT », et qu'une dépense « BOULANGERIE MARTIN » arrive
- **THEN** le système propose Courses, avec l'explication « opérations avec « boulangerie » en Courses »

#### Scenario: Prudence

- **WHEN** aucun mot du libellé n'a encore été vu, ou un seul exemple le rattache à une catégorie
- **THEN** le système ne propose pas de catégorie « probable » et la dépense reste à classer ou à vérifier

#### Scenario: Règle exacte prioritaire

- **WHEN** une règle existe pour le commerçant
- **THEN** sa catégorie est proposée avec le niveau « sûre », avant le modèle

### Requirement: Opérations à classer en tout temps

Le système SHALL regrouper par commerçant les dépenses en « Autre » qui ont un libellé (importées ou saisies) et les dépenses importées avec une proposition « à vérifier », et permettre de classer chaque groupe d'un seul choix, qui apprend la règle du commerçant.

#### Scenario: Dépense saisie en Autre

- **WHEN** un membre saisit « Coiffeur Martin » en « Autre »
- **THEN** elle apparaît dans les opérations à classer, avec une proposition si le modèle en a une

#### Scenario: Proposition à vérifier confirmée

- **WHEN** un membre confirme la catégorie d'un commerçant importé « à vérifier »
- **THEN** ses dépenses quittent les opérations à classer et le commerçant a désormais une règle sûre

#### Scenario: Nombre affiché

- **WHEN** 23 opérations sont à classer
- **THEN** le sous-onglet « Classement » de l'espace Argent porte un badge « 23 »

### Requirement: Gestion de ce que l'appli a appris

Le système SHALL lister les règles apprises par commerçant, permettre d'en changer la catégorie ou de les supprimer, et montrer le taux de propositions gardées telles quelles lors des derniers imports.

#### Scenario: Règle supprimée

- **WHEN** un membre supprime la règle « intermarche → Loisirs »
- **THEN** le prochain import propose de nouveau ce commerçant d'après le modèle

#### Scenario: Taux de réussite

- **WHEN** lors du dernier import 40 des 50 propositions ont été gardées
- **THEN** l'écran affiche 80 % pour cet import

### Requirement: Suggestions de catégories

Le système SHALL suggérer de créer une catégorie quand plusieurs opérations à classer relèvent d'une même famille de son dictionnaire intégré, et y ranger ces opérations sur accord du membre.

#### Scenario: Bricolage

- **WHEN** des dépenses Leroy Merlin et Castorama sont à classer et que le foyer n'a pas de catégorie Bricolage
- **THEN** le système suggère « Créer Bricolage » et, sur accord, crée la catégorie, y range ces dépenses et apprend les règles

### Requirement: Cloisonnement du classement

Le système SHALL réserver le classement d'un foyer à ses membres.

#### Scenario: Autre foyer

- **WHEN** un utilisateur consulte le classement, une proposition, une règle ou une suggestion d'un foyer dont il n'est pas membre
- **THEN** l'API répond `404 Not Found`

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
