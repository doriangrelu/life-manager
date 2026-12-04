## 1. Backend

- [x] 1.1 `CategoryFamilies` enrichi (énergie, assurances, télécoms, supermarchés, carburant, transports, santé, impôts, banque) avec catégories du foyer associées
- [x] 1.2 Règles de départ = familles reliées aux catégories du foyer (`SEED_WORDS` retiré)
- [x] 1.3 Classement d'un commerçant vers une nouvelle catégorie (`newCategoryName`), `family` dans les groupes
- [x] 1.4 Tests (EDF → Logement, GMF → suggestion Assurances, nouvelle catégorie depuis un groupe)

## 2. PWA

- [x] 2.1 « + Nouvelle catégorie… » dans « À classer » et dans l'import, nom pré-rempli
- [x] 2.2 Suggestions : « Ranger dans » la catégorie existante réelle

## 3. Livraison

- [x] 3.1 Navigateur, parcours natif, suite complète
- [ ] 3.2 Livraison v0.19.1

## 4. Complément v0.19.2 : apprentissage large

- [x] 4.1 `FamilyDictionary` (21 familles, enseignes + mots génériques, noms voisins de catégorie, accents indifférents)
- [x] 4.2 Mots génériques = « à vérifier » seulement, après la règle et le modèle ; terme le plus long prioritaire
- [x] 4.3 Mesure de couverture (`StartingKnowledgeCoverageTest`) : 18 % → 61 % proposés, 93 % reconnus
- [ ] 4.4 Livraison v0.19.2
