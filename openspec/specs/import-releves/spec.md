# import-releves Specification

## Purpose
Importer les relevés bancaires (OFX ou CSV de la banque) sans jamais compter deux fois une opération : propositions validées par le membre, rapprochement avec les dépenses et rentrées déjà notées, catégories apprises par commerçant, sans IA.

## Requirements

### Requirement: Lecture d'un relevé

Le système SHALL lire un relevé OFX 1.x ou le CSV de la banque (encodage Windows-1252) et en présenter les opérations à valider, sans rien enregistrer ni conserver le fichier.

#### Scenario: Relevé OFX

- **WHEN** un membre envoie un relevé OFX de 3 opérations
- **THEN** l'API renvoie les 3 opérations avec date, montant signé en centimes, libellé et décision proposée

#### Scenario: Fichier illisible

- **WHEN** un membre envoie un fichier qui n'est ni OFX ni le CSV attendu
- **THEN** l'API répond `400 Bad Request`

### Requirement: Import idempotent

Le système SHALL ne jamais enregistrer deux fois la même opération bancaire, qu'elle ait été importée, ignorée ou rapprochée.

#### Scenario: Exports qui se chevauchent

- **WHEN** un membre importe le relevé d'octobre-novembre après celui de septembre-octobre
- **THEN** les opérations d'octobre déjà traitées sont comptées « déjà importées » et ne créent rien

#### Scenario: Deux opérations identiques le même jour

- **WHEN** le CSV contient deux paiements de 2,00 € au même marchand le même jour
- **THEN** les deux sont importés, et un nouvel import du même fichier n'en crée aucun

### Requirement: Décisions proposées

Le système SHALL proposer pour chaque opération : ignorer les virements entre les comptes du titulaire, l'épargne et les retraits ; rapprocher une dépense ou une rentrée de même montant à 4 jours près ; demander confirmation pour une rentrée proche d'une rentrée récurrente ; sinon importer avec la catégorie apprise.

#### Scenario: Dépense déjà saisie

- **WHEN** le relevé contient un prélèvement de 29,99 € le 23/11 et le budget une dépense de 29,99 € le 22/11
- **THEN** l'opération est proposée « déjà dans le budget »

#### Scenario: Salaire proche d'une rentrée récurrente

- **WHEN** le relevé contient un virement reçu de 3 062,72 € et le budget une rentrée récurrente « Salaire » de 3 050 € trois jours plus tôt
- **THEN** l'association est proposée et, si le membre l'accepte, la rentrée prend le montant de 3 062,72 € sans doublon

#### Scenario: Catégorie apprise

- **WHEN** un membre a importé un paiement « Intermarché » en Courses
- **THEN** le paiement « Intermarché » suivant est proposé en Courses

### Requirement: Validation par le membre

Le système SHALL ne créer de dépense ou de rentrée que pour les opérations validées par le membre, payées par le membre choisi pour ce compte, pour tout le foyer.

#### Scenario: Import validé

- **WHEN** un membre valide 2 opérations à importer et 1 à ignorer
- **THEN** 2 dépenses sont créées et l'opération ignorée ne sera plus proposée

#### Scenario: Autre foyer

- **WHEN** un utilisateur importe dans un foyer dont il n'est pas membre
- **THEN** l'API répond `404 Not Found`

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
