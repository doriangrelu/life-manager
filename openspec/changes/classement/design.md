## Contexte

La v0.18.0 a apporté l'écran « À classer » (dépenses importées restées en « Autre », groupées par commerçant) et la règle exacte par commerçant (`category_rule`). Les règles de départ (`ImportProposals.SEED_WORDS`) ne servent que si aucune règle n'existe. Dorian veut un classement qui apprend de ses réponses, sans IA payante ni envoi extérieur (GO du 04/12 : « oui à tout »).

## Décisions

### 1. Le petit modèle : bayésien naïf sur les mots du libellé

- **Mots** : libellé passé par `BankLabels.key` (minuscules, sans accents, chiffres ni ponctuation), découpé en mots de 3 lettres et plus, sans quelques mots vides de sens (« carte », « prlv », « sepa », « paiement »…). Classe `LabelWords` (domaine).
- **Apprentissage** : toutes les dépenses du foyer qui ont un libellé et une catégorie active autre que « Autre » (au plus les 5 000 plus récentes). Chaque dépense compte une fois par mot.
- **Comptages calculés à la lecture, pas de table `word_stat`** (écart assumé par rapport à la proposition). Les comptages se refont en une requête et quelques millisecondes pour quelques milliers de dépenses. Ils restent donc toujours justes : une correction, une suppression ou l'archivage d'une catégorie sont pris en compte sans rien maintenir. « Mis à jour à chaque classement » est ainsi automatique (import, écran « À classer », saisie, correction).
- **Calcul** : bayésien naïf **sans préférence pour les grosses catégories** (chaque catégorie part à égalité ; sinon « Courses », très fréquente, avalerait tout). Pour chaque mot connu : P(catégorie | mot) = (dépenses de la catégorie avec ce mot + 1/K) / (dépenses avec ce mot + 1), K = nombre de catégories apprises. Les mots se combinent en somme de logarithmes, puis on garde la probabilité de la meilleure. La **confiance est rendue en pour cent entier** (0 à 100) : aucun nombre à virgule ne sort du calcul, ni dans un champ, ni en base, ni dans l'API (règle ArchUnit respectée : les nombres à virgule restent des variables locales du calcul).
- **Prudence (seuil interne, sans curseur)** :
  - « probable » : confiance ≥ 75 % **et** au moins 2 dépenses de la catégorie partagent le mot qui pèse le plus ;
  - « à vérifier » : confiance ≥ 50 % et au moins 1 dépense partage un mot ;
  - sinon rien n'est proposé : la ligne reste « à classer ».
  - Un libellé dont aucun mot n'est connu ne donne rien.
- **Explication** : le mot le plus fréquent dans la catégorie proposée et son nombre : « 12 opérations avec « boulangerie » en Courses ».
- Classes : `CategoryModel` (domaine, construit à partir des exemples, immuable), `CategoryGuess` (catégorie, niveau, confiance, explication).

### 2. Ordre de proposition (`CategoryGuesser`, service applicatif)

| Source | Niveau |
|---|---|
| Règle exacte du commerçant (`category_rule`) | `SURE` (« sûre ») |
| Modèle confiant | `LIKELY` (« probable ») |
| Règle de départ (`SEED_WORDS`) | `LIKELY` |
| Modèle hésitant | `CHECK` (« à vérifier ») |
| Rien | `NONE` (« à classer ») |

Une règle vers « Autre » (« laisser en Autre ») reste une règle sûre. Les rentrées gardent la seule règle exacte (pas de modèle : trop peu nombreuses).

### 3. Import

- `PreviewLine` gagne `confidence` et `explanation`.
- La ligne envoyée à l'import porte en plus `proposedCategoryId` et `confidence` (ce que l'appli avait proposé).
- **`to_review`** (migration V11, sur `bank_operation`) : une dépense importée telle que proposée avec le niveau « à vérifier » est marquée ; elle apparaît dans « À classer » jusqu'à ce qu'un membre confirme ou corrige son commerçant.
- **Taux de réussite** : table `import_feedback` (une ligne par import : propositions faites, propositions gardées telles quelles). L'écran montre les 5 derniers imports et le total. Le taux est calculé en pour cent entier.
- PWA : pastille de niveau sur chaque ligne, filtre « À vérifier », et quand on change la catégorie d'une ligne, proposition « Appliquer aux N autres lignes de ce commerçant ».

### 4. Sous-onglet « Classement » (section `classification`, `#/classement`)

Dans l'espace Argent, après Bilan, visible pour tous (pas lié à l'option « Rentrées et bilan »). Badge = nombre d'opérations à classer. Le lien du Budget (« N opérations à classer ») y mène ; l'écran plein écran de la v0.18.0 disparaît.

Routes sous `/api/households/{h}/classification` (toutes par `BudgetAccess`, foyer étranger → 404) :

| Route | Rôle |
|---|---|
| `GET` | vue complète : groupes à classer (avec proposition du modèle), règles apprises, derniers imports, suggestions de catégories |
| `GET /count` | nombre d'opérations à classer (badge) |
| `GET /guess?label=` | catégorie proposée pour un libellé (saisie à la main) |
| `POST /merchants/{clé}` `{categoryId \| null}` | classe tout le commerçant (Autre + à vérifier), apprend la règle ; `null` = laisser en Autre. Remplace `POST /expenses/unclassified/{clé}` |
| `PUT /rules/{clé}` `{categoryId}` | change une règle (imports suivants seulement) |
| `DELETE /rules/{clé}` | oublie une règle |
| `POST /suggestions/{famille}` | crée (ou réactive) la catégorie de la famille et y range les groupes concernés |

`GET /expenses/unclassified` disparaît (remplacé par `GET /classification`).

- **À classer** = toutes les dépenses en « Autre » qui ont un libellé (importées ou saisies), hors commerçants « laissés en Autre », plus les dépenses marquées `to_review`. Groupées par commerçant (`merchant_key`, sinon clé du libellé). Chaque groupe montre la proposition du modèle : un toucher pour l'accepter.
- **Ce que l'appli a appris** : règles (commerçant, catégorie, nombre de dépenses), modifiables et supprimables ; taux de réussite des derniers imports.
- **Suggestions** : petit dictionnaire intégré `CategoryFamilies` (bricolage, animaux, sport, santé, carburant, enfants, restaurants, voyages, vêtements, informatique), mots ou expressions cherchés dans la clé du commerçant. Une famille est suggérée dès 2 commerçants ou 3 opérations à classer. Si la catégorie existe déjà, la suggestion devient « ranger dans … ».

### 5. Saisie à la main (`ExpenseForm`)

Après 3 lettres de libellé (attente de 400 ms), la PWA demande `GET /guess`. Si une catégorie « sûre » ou « probable » revient et diffère de celle choisie, une pastille « Proposé : Courses » apparaît sous le champ. Un toucher l'applique ; sinon rien ne change (jamais imposée).

## Risques

- Libellés saisis à la main parfois vagues (« courses ») : le modèle les apprend comme les autres, la prudence évite les propositions sur un seul exemple.
- Performance : le modèle est reconstruit à chaque appel ; pour 5 000 dépenses, quelques millisecondes. Un cache viendra seulement si besoin.
