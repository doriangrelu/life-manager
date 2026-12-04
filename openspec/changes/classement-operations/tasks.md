## 1. Recherche et filtre (PWA)

- [x] 1.1 `lib/operationSearch.ts` (texte sans accents, montant « 29,99 »/« 29 », catégorie, personne) + tests
- [x] 1.2 Barre de recherche et filtre par catégorie dans le Budget (puce à retirer, nombre et total)

## 2. À classer

- [x] 2.1 Migration budget V10 : `merchant_key` sur `bank_operation`, rempli à l'import
- [x] 2.2 `GET /expenses/unclassified` (groupes par commerçant des dépenses importées en « Autre »)
- [x] 2.3 `POST /expenses/unclassified/{clé}` : reclasser le groupe et apprendre la règle, ou le laisser en « Autre »
- [x] 2.4 Tests d'intégration (reclassement, règle apprise, autre foyer → 404)
- [x] 2.5 PWA : lien « N opérations à classer », écran plein écran par commerçant

## 3. Livraison

- [x] 3.1 Navigateur (mobile, bureau, clair, sombre), parcours natif, doc
- [ ] 3.2 Livraison v0.18.0
