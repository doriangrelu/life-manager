## Pourquoi

Retour de Dorian après son premier vrai import (v0.17.1, 04/12) : l'import fonctionne, mais
1. il faut pouvoir **rechercher** les opérations du mois et les **filtrer par catégorie** ;
2. beaucoup d'opérations importées tombent en **« Autre »** : les règles n'apprennent qu'au moment de l'import, ligne par ligne.

Décision prise avec Dorian (« Oui, lance-toi ») : v0.18.0, **sans IA**. L'IA pour les seuls noms de commerçants inconnus reste une option pour plus tard, par-dessus cet écran.

## Ce qui change (v0.18.0)

### A. Recherche et filtre dans le Budget (PWA seule)

- **Recherche** au-dessus de « Opérations du mois » : libellé, catégorie, montant (« 29,99 » ou « 29 »), personne. Sans accents ni majuscules, au fil de la frappe.
- **Filtre par catégorie** : liste « Toutes les catégories » à côté de la recherche (le toucher sur une catégorie de « Par catégorie » ouvre déjà son budget prévu : on ne change pas ce geste). Une puce « Courses ✕ » rappelle le filtre actif. Le filtre se combine avec la recherche et avec Tout / Dépenses / Rentrées.
- La liste dit combien d'opérations correspondent et leur total.

### B. Écran « À classer »

- **Accès** : depuis le Budget, un lien « 42 opérations à classer » apparaît quand des opérations importées sont en « Autre ».
- **Regroupement par commerçant** (clé de marchand de l'import), du plus fréquent au moins fréquent : nom, nombre d'opérations, total, dernière date.
- **Un seul choix par commerçant** : la catégorie choisie reclasse d'un coup **toutes** ses opérations en « Autre » (les autres catégories ne bougent pas), et la **règle est retenue** pour les imports suivants.
- « Laisser en Autre » pour un commerçant : il ne revient plus dans la liste (prélèvements PayPal, par exemple).

## Impact

- **Base de données** :
  - `bank_operation` gagne la clé du marchand, pour regrouper : migration budget V10, déjà vide pour les imports passés ;
  - les opérations importées avant cette version sont regroupées par libellé de dépense, ce qui donne le même résultat puisque le libellé est le nom nettoyé du commerçant.
- **Backend `budget`** :
  - `GET /expenses/unclassified` : groupes par commerçant des dépenses importées en « Autre » ;
  - `POST /expenses/unclassified/{clé}` : `{categoryId}` reclasse le groupe et apprend la règle, ou `{keep: true}` le laisse en « Autre » (règle vers « Autre ») ;
  - les deux routes passent par `BudgetAccess`.
- **PWA** : barre de recherche et filtre dans `BudgetView` / `OperationList`, écran `UnclassifiedView` (plein écran mobile, comme l'import).
- Pas d'IA, aucun envoi extérieur.
