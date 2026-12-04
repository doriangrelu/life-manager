## Pourquoi

Recette de la v0.19.0 par Dorian (04/12) : « il faudrait pouvoir aussi créer la catégorie qui va bien assez vite depuis l'opération à classifier. Après je voudrais aussi que tu essaies d'améliorer le modèle derrière car par exemple il ne trouve rien pour EDF, GMF etc... » GO donné pour une v0.19.1.

Le modèle local n'apprend que des dépenses déjà classées du foyer : un organisme jamais classé (EDF, GMF…) ne peut pas être reconnu. Les règles de départ ne couvraient que quelques supermarchés et abonnements.

## Ce qui change (v0.19.1)

1. **Connaissances de départ élargies** : le dictionnaire intégré des familles devient la seule source des règles de départ. Il couvre énergie et eau (EDF, Engie…), assurances (GMF, MAAF, MACIF, MATMUT, AXA, Allianz…), télécoms et abonnements, supermarchés, carburant, transports (SNCF, autoroutes, parkings…), santé et mutuelles, impôts (DGFiP), frais bancaires, en plus des familles existantes.
   - Chaque famille est reliée à une catégorie du foyer quand le nom correspond (ex. Énergie → « Énergie », sinon « Logement » ; Carburant → « Carburant », sinon « Transport »). La proposition est alors « probable ».
   - Sans catégorie correspondante (ex. pas de catégorie « Assurances »), rien n'est imposé : la famille sert à **suggérer de créer** la catégorie.
2. **Nouvelle catégorie en un geste** depuis un commerçant à classer : « + Nouvelle catégorie… » dans le choix, nom pré-rempli avec la famille reconnue (« Assurances » pour GMF). Le groupe y est rangé et la règle apprise. Même choix dans l'écran d'import.

## Complément v0.19.2 (précision de Dorian : « essaye de faire un apprentissage assez large pour me faire gagner du temps »)

- Dictionnaire large (`FamilyDictionary`) : plusieurs centaines d'enseignes et d'organismes français courants en 21 familles. Les familles : énergie et eau, assurances, santé et mutuelles, télécoms et abonnements, supermarchés et alimentaire, carburant, transports et péages, auto (garages, contrôle technique), impôts et administration, banque et frais, restaurants et livraison, bricolage et maison, vêtements, sport, enfants, animaux, voyages et hôtels, informatique, achats en ligne, beauté, cadeaux.
- Chaque famille porte des noms voisins de catégorie (sans tenir compte des accents) : par exemple « Alimentation » ou « Supermarché » pour les supermarchés.
- Les mots génériques (« pharmacie », « boulangerie », « garage », « dr », « coiffeur », « péage », « station »…) sont des indices faibles. Ils donnent au mieux « à vérifier », jamais « sûre », et ne passent qu'après les règles apprises et le modèle.
- Mesure sur 96 libellés fictifs d'un relevé courant, pour un foyer neuf (catégories par défaut, rien d'appris) :
  - avant (v0.19.0) : 18 % des opérations ont une catégorie proposée ;
  - après : 61 % (50 « probables », 9 « à vérifier ») ;
  - 93 % des libellés sont reconnus par une famille ; les autres familles servent à suggérer la catégorie à créer.

## Impact

- Backend `budget` : `CategoryFamilies` (familles, catégories du foyer associées, termes), `CategoryGuesser`/`HouseholdGuesser` (règles de départ = familles), `POST /classification/merchants/{clé}` accepte `newCategoryName`, `family` dans chaque groupe à classer. Pas de migration.
- PWA : `GroupCard` (nouvelle catégorie), `StatementImport` (nouvelle catégorie), libellé des suggestions selon la catégorie existante.
- Tests : EDF et GMF reconnus, nouvelle catégorie depuis un groupe.
