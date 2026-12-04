## ADDED Requirements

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

## MODIFIED Requirements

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
