## Pourquoi

Recette de la v0.19.0 par Dorian (04/12) : « il faudrait pouvoir aussi créer la catégorie qui va bien assez vite depuis l'opération à classifier. Après je voudrais aussi que tu essaies d'améliorer le modèle derrière car par exemple il ne trouve rien pour EDF, GMF etc... » GO donné pour une v0.19.1.

Le modèle local n'apprend que des dépenses déjà classées du foyer : un organisme jamais classé (EDF, GMF…) ne peut pas être reconnu. Les règles de départ ne couvraient que quelques supermarchés et abonnements.

## Ce qui change (v0.19.1)

1. **Connaissances de départ élargies** : le dictionnaire intégré des familles devient la seule source des règles de départ. Il couvre énergie et eau (EDF, Engie…), assurances (GMF, MAAF, MACIF, MATMUT, AXA, Allianz…), télécoms et abonnements, supermarchés, carburant, transports (SNCF, autoroutes, parkings…), santé et mutuelles, impôts (DGFiP), frais bancaires, en plus des familles existantes.
   - Chaque famille est reliée à une catégorie du foyer quand le nom correspond (ex. Énergie → « Énergie », sinon « Logement » ; Carburant → « Carburant », sinon « Transport »). La proposition est alors « probable ».
   - Sans catégorie correspondante (ex. pas de catégorie « Assurances »), rien n'est imposé : la famille sert à **suggérer de créer** la catégorie.
2. **Nouvelle catégorie en un geste** depuis un commerçant à classer : « + Nouvelle catégorie… » dans le choix, nom pré-rempli avec la famille reconnue (« Assurances » pour GMF). Le groupe y est rangé et la règle apprise. Même choix dans l'écran d'import.

## Impact

- Backend `budget` : `CategoryFamilies` (familles, catégories du foyer associées, termes), `CategoryGuesser`/`HouseholdGuesser` (règles de départ = familles), `POST /classification/merchants/{clé}` accepte `newCategoryName`, `family` dans chaque groupe à classer. Pas de migration.
- PWA : `GroupCard` (nouvelle catégorie), `StatementImport` (nouvelle catégorie), libellé des suggestions selon la catégorie existante.
- Tests : EDF et GMF reconnus, nouvelle catégorie depuis un groupe.
