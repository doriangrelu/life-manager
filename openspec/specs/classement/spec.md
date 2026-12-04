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
Un dictionnaire intégré de familles de dépenses (29 familles depuis la v0.20.0) SHALL relier les enseignes connues à une catégorie du foyer au nom voisin : proposition « probable » pour une enseigne, « à vérifier » pour un mot générique. Ce dictionnaire est le même pour tous les foyers et figé dans le code ; ce qui est appris reste dans le foyer.

#### Scenario: EDF
- **WHEN** un foyer qui a une catégorie « Logement » importe un prélèvement EDF
- **THEN** l'appli propose Logement, probable

#### Scenario: Famille sans catégorie
- **WHEN** le foyer n'a aucune catégorie voisine de la famille reconnue
- **THEN** rien n'est proposé et la famille sert à suggérer la catégorie à créer

#### Scenario: Mot générique
- **WHEN** le libellé ne contient qu'un mot générique (« pharmacie »)
- **THEN** la proposition reste « à vérifier »

#### Scenario: Prélèvement au nom trop court
- **WHEN** un prélèvement « CRÉANCIER - C - Référence » est importé
- **THEN** le commerçant retenu est le créancier, pas « C »

### Requirement: Nouvelle catégorie depuis un commerçant à classer

Le système SHALL permettre de créer une catégorie au moment de classer un commerçant : ses opérations y sont rangées et la règle est apprise.

#### Scenario: Assurances créée depuis GMF

- **WHEN** un membre choisit « + Nouvelle catégorie… » pour GMF et valide « Assurances »
- **THEN** la catégorie Assurances existe, les opérations GMF y sont rangées et les prochains imports la proposent

### Requirement: Classement à la chaîne
L'appli SHALL proposer un mode plein écran qui présente les commerçants à classer un par un, la proposition en gros bouton et quelques autres catégories probables, dans l'ordre : probables, à vérifier, sans proposition, puis du plus fréquent au moins fréquent. Le dernier choix MUST pouvoir être annulé.

#### Scenario: Enchaînement
- **WHEN** Dorian accepte la proposition d'un commerçant
- **THEN** ses opérations sont rangées, la règle est apprise et le commerçant suivant s'affiche

#### Scenario: Annuler
- **WHEN** Dorian touche « Annuler » après avoir rangé un commerçant
- **THEN** ses opérations retrouvent leur catégorie et leur marque « à vérifier », et la règle d'avant est remise

#### Scenario: Passer
- **WHEN** Dorian touche « Passer »
- **THEN** le commerçant revient à la fin de la file sans rien changer

### Requirement: Indices supplémentaires du modèle
Le modèle SHALL tenir compte de la tranche de montant (jamais seule), des mots tronqués (préfixe de 5 lettres au moins), et compter double les dépenses importées classées ou corrigées à la main. Quand moins de 70 % des propositions des derniers imports ont été gardées (au moins 20), le modèle MUST exiger 90 % de confiance pour une proposition « probable ».

#### Scenario: Mot tronqué
- **WHEN** des dépenses « Intermarché » sont classées en Courses et qu'arrive « INTERMARC »
- **THEN** l'appli propose Courses

#### Scenario: Montant seul
- **WHEN** aucun mot du libellé n'est connu
- **THEN** aucune proposition n'est faite, quel que soit le montant

### Requirement: Commerçant mensuel
Un commerçant à classer présent au moins 3 mois consécutifs avec des montants proches (écart de 15 % au plus) SHALL être signalé « Revient chaque mois ». Sans autre proposition, la catégorie « Abonnements » du foyer, si elle existe, est proposée à vérifier.

#### Scenario: Abonnement inconnu
- **WHEN** « STREAMZ » est prélevé 9,99 € trois mois de suite
- **THEN** il est signalé « Revient chaque mois » et proposé en Abonnements, à vérifier

### Requirement: Correction depuis le Budget
Changer la catégorie d'une dépense importée SHALL mettre à jour la règle de son commerçant et retirer sa marque « à vérifier ».

#### Scenario: Correction d'une dépense importée
- **WHEN** Dorian passe une dépense importée « Amazon » d'Achats en ligne à Informatique depuis le Budget
- **THEN** les prochains imports « Amazon » sont proposés en Informatique, comme règle sûre
