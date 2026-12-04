## 1. Modèle local (backend)

- [x] 1.1 `LabelWords`, `CategoryModel`, `CategoryGuess` (domaine) + tests (apprend, généralise sur un mot, reste prudent)
- [x] 1.2 `CategoryFamilies` (dictionnaire de familles) + tests
- [x] 1.3 Port `ClassificationData` (dépenses classées du foyer) et service `CategoryGuesser` (règle > modèle > départ)

## 2. Classement (backend)

- [x] 2.1 Migration budget V11 : `bank_operation.to_review`, table `import_feedback`, effacement du foyer
- [x] 2.2 Import : confiance et explication dans la prévisualisation ; `proposedCategoryId`/`confidence` à l'import, `to_review`, retour d'import
- [x] 2.3 À classer en tout temps (Autre avec libellé + à vérifier) et classement d'un commerçant
- [x] 2.4 Routes `/classification` (vue, compte, proposition, règles, suggestions) ; ancienne route `/expenses/unclassified` retirée
- [x] 2.5 Tests d'intégration (vue, classement, règles, suggestion, proposition, foyer étranger → 404)

## 3. PWA

- [x] 3.1 Section `classification` (#/classement) dans l'espace Argent avec badge ; le lien du Budget y mène
- [x] 3.2 Écran : À classer, Ce que l'appli a appris, Suggestions
- [x] 3.3 Import : niveau de confiance, filtre « À vérifier », appliquer au commerçant
- [x] 3.4 `ExpenseForm` : catégorie proposée d'après le libellé
- [x] 3.5 Tests vitest

## 4. Livraison

- [x] 4.1 Navigateur (mobile, bureau, clair, sombre), parcours natif, doc
- [x] 4.2 Livraison v0.19.0
