## 1. Moteur

- [x] 1.1 Bug « C » : nom de prélèvement de moins de 3 lettres → créancier (test)
- [x] 1.2 `CategoryModel` : tranche de montant (demi-poids, jamais seule), préfixes de mots, poids des corrections, seuil prudent, classement des catégories (tests)
- [x] 1.3 Migration V12 `bank_operation.corrected` ; marquée à l'import (proposition changée ou absente), au classement d'un commerçant, à la correction depuis le Budget
- [x] 1.4 Prudence d'après les derniers imports ; régularité mensuelle des groupes
- [x] 1.5 Dictionnaire élargi (nouvelles familles et enseignes), mesure de couverture

## 2. Classement à la chaîne

- [x] 2.1 Groupes : `alternatives`, `monthly`, `expenseIds` ; route d'annulation (contrôle d'accès, test d'intégration)
- [x] 2.2 `CorrectExpense` met à jour la règle du commerçant (test d'intégration)
- [x] 2.3 PWA : file (`lib/classificationRun.ts` + tests), plein écran `ClassificationRun`, régularité dans `GroupCard`
- [x] 2.4 Navigateur (mobile et bureau, clair et sombre), parcours natif

## 3. Livraison

- [x] 3.1 Suite complète, commit, push
- [x] 3.2 Livraison v0.20.0 et vérification en production
