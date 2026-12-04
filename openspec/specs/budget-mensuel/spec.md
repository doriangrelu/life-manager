# budget-mensuel Specification

## Purpose
Donner aux membres d'un foyer une vue claire de leurs dépenses d'un mois : combien au total, dans quelles catégories, payé par qui et pour qui.

## Requirements

### Requirement: Total et répartition par catégorie

Le système SHALL fournir, pour un foyer et un mois donnés, le total des dépenses datées de ce mois et le total par catégorie (catégories archivées comprises), du plus grand au plus petit montant.

#### Scenario: Mois avec dépenses

- **WHEN** un membre consulte un mois comportant 30 € et 25 € en « Courses » et 45 € en « Transport »
- **THEN** il obtient un total de 100 €, puis « Courses » 55 € et « Transport » 45 €, triés par montant décroissant

#### Scenario: Mois sans dépense

- **WHEN** un membre consulte un mois sans aucune dépense
- **THEN** il obtient un total de 0 € et des répartitions vides

### Requirement: Répartition par personne

Le système SHALL fournir, pour le même mois, le total payé par chaque membre et le total des dépenses faites pour chaque bénéficiaire, « commun » compris.

#### Scenario: Payé par et pour

- **WHEN** Alice a payé 60 € pour le commun et Bob 40 € pour Alice dans le mois
- **THEN** la vue indique Alice 60 € et Bob 40 € côté payeurs, commun 60 € et Alice 40 € côté bénéficiaires

### Requirement: Détail des dépenses du mois

Le système SHALL fournir la liste des dépenses du mois avec toutes leurs informations, de la plus récente à la plus ancienne selon leur date.

#### Scenario: Liste

- **WHEN** un membre consulte le détail d'un mois
- **THEN** il obtient chaque dépense du mois (montant, catégorie, date, payeur, bénéficiaire, libellé), la plus récente en premier

### Requirement: Cloisonnement de la vue mensuelle

Le système SHALL réserver la vue mensuelle d'un foyer à ses membres.

#### Scenario: Non-membre

- **WHEN** un utilisateur qui n'est pas membre du foyer consulte sa vue mensuelle
- **THEN** l'API répond `404 Not Found`

### Requirement: Écran du mois dans la PWA

La PWA SHALL afficher la vue du mois en cours pour le foyer sélectionné, avec les noms des membres, et permettre de passer au mois précédent ou suivant, de revenir en un geste au mois en cours depuis un autre mois, ainsi que de modifier ou supprimer une dépense depuis la liste.

#### Scenario: Navigation entre les mois

- **WHEN** un membre ouvre l'écran du mois puis demande le mois précédent
- **THEN** la vue du mois précédent s'affiche

#### Scenario: Retour au mois en cours

- **WHEN** un membre consulte le budget de juin 2026 alors qu'on est en novembre 2026 et touche « Aujourd'hui »
- **THEN** la vue de novembre 2026 s'affiche et le bouton « Aujourd'hui » disparaît

### Requirement: Rentrées et résultat du mois

Pour un foyer qui suit ses rentrées, la vue mensuelle SHALL présenter, en plus des dépenses, le total des rentrées du mois, leur liste, et le résultat du mois (rentrées moins dépenses), positif ou négatif. Pour un foyer qui ne suit pas ses rentrées, la vue mensuelle SHALL rester inchangée.

#### Scenario: Mois dans le vert

- **WHEN** un foyer qui suit ses rentrées a 3 000 € de rentrées et 2 400 € de dépenses en novembre 2026
- **THEN** la vue de novembre 2026 affiche Dépensé 2 400 €, Rentré 3 000 € et un résultat de +600 €

#### Scenario: Suivi désactivé

- **WHEN** un foyer qui ne suit pas ses rentrées ouvre son budget
- **THEN** le bandeau et le bouton d'ajout sont ceux d'avant ce changement

### Requirement: Opérations du mois en une liste

Pour un foyer qui suit ses rentrées, la vue mensuelle SHALL présenter dépenses et rentrées dans une seule liste « Opérations du mois », triée par date (la plus récente en premier), avec des filtres Tout, Dépenses et Rentrées. Une rentrée SHALL se distinguer d'une dépense par une pastille et un montant verts précédés de « + ». Sans suivi des rentrées, la liste SHALL rester celle des dépenses du mois.

#### Scenario: Liste mêlée

- **WHEN** un foyer qui suit ses rentrées a un salaire le 28 et des courses le 27
- **THEN** la liste montre d'abord le salaire en vert « + », puis les courses

#### Scenario: Filtre

- **WHEN** le membre choisit le filtre Rentrées
- **THEN** seules les rentrées du mois restent affichées

### Requirement: Mise en avant de l'option dans le Budget

Pour un foyer qui ne suit pas ses rentrées, l'écran Budget SHALL proposer une carte discrète présentant l'option « Rentrées et bilan ». Le propriétaire SHALL pouvoir l'activer depuis cette carte ; les autres membres SHALL être invités à le demander au propriétaire. La carte SHALL pouvoir être fermée, définitivement sur l'appareil, et SHALL disparaître une fois l'option active.

#### Scenario: Activation depuis le Budget

- **WHEN** le propriétaire touche « Activer » sur la carte
- **THEN** l'option est activée, la carte disparaît et l'écran Bilan apparaît

#### Scenario: Carte fermée

- **WHEN** un membre ferme la carte
- **THEN** elle ne réapparaît plus sur cet appareil

### Requirement: Dépenses de projet hors budget

Le système SHALL écarter des totaux du mois, des catégories, du budget prévu, du reste à vivre et du bilan les dépenses rattachées à un projet dont l'option « compte dans le budget du mois » est décochée, tout en les gardant dans la liste des opérations du mois, marquées « Budget à part ».

#### Scenario: Projet hors budget

- **WHEN** une dépense de 800 € est rattachée au projet « Vacances », réglé hors budget, en juillet
- **THEN** le total dépensé de juillet, sa catégorie et le bilan ne comptent pas ces 800 €, et la dépense figure dans les opérations de juillet avec la mention « Budget à part »

#### Scenario: Projet compté

- **WHEN** une dépense de 400 € est rattachée au projet « Salle de bain », compté dans le budget
- **THEN** elle compte dans le total du mois, sa catégorie et le bilan comme toute dépense

#### Scenario: Changement d'option

- **WHEN** un membre décoche l'option d'un projet qui a déjà des dépenses
- **THEN** ces dépenses sortent des totaux de tous les mois concernés

### Requirement: Recherche et filtre des opérations du mois

La PWA SHALL permettre de rechercher les opérations du mois (libellé, catégorie, montant, personne) et de les filtrer par catégorie, en affichant le nombre et le total des opérations retenues.

#### Scenario: Recherche par montant

- **WHEN** un membre tape « 29,99 » dans la recherche
- **THEN** seules les opérations de 29,99 € restent affichées, avec leur nombre et leur total

#### Scenario: Filtre par catégorie

- **WHEN** un membre choisit la catégorie Courses dans le filtre des opérations
- **THEN** la liste ne montre que les opérations de Courses, jusqu'à ce qu'il retire le filtre
