## Pourquoi

Retour de Dorian sur la v0.19.2 (04/12) : « On pourrait avoir un mode opération de volume, où tu te mets en mode classement et il te présente les cas simples les uns à la suite ? Tu penses pouvoir encore alimenter le petit moteur de base pour qu'il soit encore un peu plus intelligent ? » Puis : « Oui à tout, une seule v0.20.0 », « n'hésite pas à charger le modèle de base pour avoir plus de propositions ».

Il a aussi relevé un prélèvement nommé « C » (nom de créancier mal lu), et il faut tenir une promesse : corriger la catégorie d'une dépense importée depuis le Budget doit aussi corriger la règle de son commerçant.

## Ce qui change (v0.20.0)

1. **Classement à la chaîne** : un bouton « Classer à la chaîne » dans « À classer » ouvre un plein écran qui présente un commerçant à la fois.
   - La catégorie proposée apparaît en gros bouton. En dessous, 3 ou 4 autres catégories probables (meilleures catégories du modèle, puis les plus utilisées du foyer).
   - Autres choix : « Autre catégorie… », « + Nouvelle catégorie… », « Laisser en Autre », « Passer » (le commerçant revient en fin de file).
   - Un compteur et une barre de progression ; « Annuler » défait le dernier choix (catégorie, marque « à vérifier » et règle d'avant).
   - Ordre : propositions probables, puis à vérifier, puis sans proposition ; à niveau égal, le commerçant qui a le plus d'opérations d'abord.
2. **Moteur plus malin** (toujours local, par foyer, sans IA) :
   - **Bug « C »** : un prélèvement dont le nom fait moins de 3 lettres prend le nom du créancier.
   - **Montant** : la tranche de montant est un indice de plus (une petite somme ressemble plus à une boulangerie qu'à un loyer). Elle compte à moitié d'un mot et ne suffit jamais seule.
   - **Morceaux de mots** : un mot tronqué par la banque (« intermarc ») retrouve le mot connu qui commence pareil (5 lettres au moins).
   - **Corrections** : une dépense importée dont la catégorie a été choisie ou corrigée à la main compte double dans l'apprentissage.
   - **Prudence** : si les derniers imports ont eu beaucoup de propositions changées (moins de 70 % gardées sur au moins 20), le modèle n'est « probable » qu'à partir de 90 % au lieu de 75 %.
   - **Régularité** : un commerçant qui revient chaque mois (3 mois consécutifs au moins, montants proches) est signalé « Revient chaque mois ». Sans autre proposition, l'appli propose « Abonnements » si le foyer a cette catégorie (à vérifier), et un lien mène aux Récurrents.
   - **Dictionnaire élargi**, après recherches sur les enseignes : nouvelles familles (logement et loyers, dons et associations, scolarité, location de matériel, culture et loisirs, jeux d'argent, tabac et presse, poste et colis) et enseignes en plus dans les familles existantes (restauration rapide, boulangeries en chaîne, bricolage, jardineries, ameublement, cinémas…).
3. **Correction depuis le Budget** : changer la catégorie d'une dépense importée met à jour la règle de son commerçant, retire la marque « à vérifier », et la dépense compte comme une correction pour le modèle.

## Impact

- Backend `budget` :
  - migration V12 : `bank_operation.corrected` ;
  - `BankLabels`, `CategoryModel` (montant, préfixes, poids, prudence, classement des catégories), `HouseholdGuesser`, `FamilyDictionary` ;
  - groupes à classer : `alternatives`, `monthly`, `expenseIds` ;
  - nouvelle route `POST /classification/merchants/{clé}/undo` ;
  - `CorrectExpense` apprend la règle.
- PWA : `ClassificationRun` (plein écran), `GroupCard` (régularité), `lib/classificationRun.ts` (ordre de la file, tests).
- Rien n'est partagé entre foyers : le dictionnaire de départ est le même pour tous et figé dans le code, tout ce qui est appris reste dans le foyer.
