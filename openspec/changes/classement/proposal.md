## Pourquoi

Demande de Dorian (04/12, après la v0.18.0) : la catégorisation doit devenir un **espace permanent**, pas une étape de l'import.
- Il doit toujours y avoir des opérations à classer sous la main.
- Un **petit modèle local** doit apprendre de ses réponses pour s'améliorer d'un import à l'autre.
- Un sous-menu doit permettre de **gérer cet entraînement**.
- L'appli doit pouvoir **suggérer des catégories**.

Toujours **sans IA payante** : tout tourne dans le serveur actuel, rien ne sort. Une IA, par exemple Haiku sur les seuls noms de commerçants inconnus, reste une option pour plus tard.

## Ce que je propose (v0.19.0, à valider)

### Le petit modèle local

- **Principe** : un classifieur bayésien naïf, le même que les filtres anti-spam, entraîné sur **toutes les dépenses déjà classées du foyer** (saisies à la main, importées, reclassées). Il raisonne sur les **mots du libellé** nettoyé, pas seulement sur le nom exact du commerçant.
  - Exemple : après quelques « BOULANGERIE … » en Courses, une boulangerie jamais vue est proposée en Courses.
- **Taille** : quelques Ko de comptages par foyer (mot × catégorie), en base. Ils sont mis à jour à chaque classement et se recalculent entièrement en une requête si besoin. Une prédiction prend quelques millisecondes.
- **Ordre de proposition** :
  1. la règle exacte du commerçant, déjà apprise ;
  2. sinon le modèle, avec un **niveau de confiance** ;
  3. sinon les règles de départ.
- **Niveaux affichés** : « sûre » (règle), « probable » (modèle confiant), « à vérifier » (modèle hésitant), « à classer » (rien). En dessous du seuil de confiance, la ligne reste à classer plutôt que de proposer n'importe quoi.
- **Explication courte** au toucher : « proposé car 12 opérations avec « boulangerie » en Courses ».

### Sous-onglet « Classement » dans l'espace Argent

À côté de Budget, Récurrents et Bilan, avec un **badge** du nombre d'opérations à classer. L'écran « À classer » de la v0.18.0 y déménage ; le lien du Budget y mène.

1. **À classer**, en tout temps :
   - les dépenses en « Autre », importées ou saisies à la main ;
   - les propositions « à vérifier » des derniers imports.

   Le tout est groupé par commerçant, et un choix vaut pour tout le groupe. Chaque réponse crée ou met à jour la règle et entraîne le modèle.
2. **Ce que l'appli a appris** :
   - les règles par commerçant (« intermarché → Courses »), modifiables et supprimables ;
   - le **taux de réussite** : la part des propositions acceptées sans correction lors des derniers imports, pour voir si le modèle progresse.
3. **Suggestions de catégories** : quand plusieurs groupes à classer relèvent d'une même famille, l'appli propose de créer la catégorie et d'y ranger les opérations. Par exemple : « 14 opérations ressemblent à du bricolage (Leroy Merlin, Castorama, Point P…) : créer « Bricolage » ? ».
   - Les familles viennent d'un **petit dictionnaire intégré**, modifiable dans le code : bricolage, animaux, sport, santé, carburant, enfants, restaurants, voyages, vêtements, informatique.
   - Il ne peut donc pas inventer une famille hors de cette liste. C'est la place naturelle d'une future IA.

### Pendant l'import

- **Regroupement par commerçant** dans l'écran « À valider » : changer la catégorie d'une ligne propose d'appliquer le choix aux autres lignes du même commerçant.
- **Niveau de confiance** affiché, et un filtre « à vérifier » pour ne relire que les propositions incertaines.

## Réponses de Dorian (04/12) : « Oui à tout, suis tes recommandations et lance-toi »

Sous-onglet « Classement » ; suggestion de catégorie aussi en saisie à la main ; seuil de prudence interne (pas de curseur) ; tout en v0.19.0.

## Questions pour Dorian (posées)

1. **Nom du sous-onglet** : « Classement » te va ? (Autres idées : « Catégories », « À classer ».)
2. **Saisie à la main** : quand tu tapes un libellé dans « Nouvelle dépense », le modèle peut aussi proposer la catégorie, sans jamais l'imposer. On l'ajoute ? *Recommandé : oui, c'est gratuit et ça entraîne le modèle.*
3. **Seuil de prudence** : en cas de doute, je préfère « à classer » plutôt qu'une proposition fausse. Ce réglage reste interne, ou tu veux un curseur « prudent / audacieux » dans « Ce que l'appli a appris » ? *Recommandé : interne, pour garder l'écran simple.*
4. **Découpage** : tout en v0.19.0 (modèle + sous-onglet + suggestions) ? *Recommandé : oui.*

## Impact (si validé)

- **Backend `budget`** :
  - tables `word_stat` (foyer, mot, catégorie, compte) et `import_feedback` (proposition acceptée ou corrigée, pour le taux de réussite) : migration V11 ;
  - service `CategoryModel` (apprentissage et prédiction, entiers seulement : pas de nombre décimal dans le métier) ;
  - routes `GET /classification` (à classer, règles, taux, suggestions), `PUT`/`DELETE` d'une règle, `POST` de création de catégorie suggérée ;
  - la prévisualisation d'import utilise le modèle.
- **PWA** : section `classification` dans l'espace Argent (navigation), écran à trois parties, badge, confiance et regroupement dans `StatementImport`, suggestion dans `ExpenseForm` (si oui à la question 2).
- **Tests** : modèle (apprend, généralise sur un mot, reste prudent), intégration (règles, suggestions, foyer étranger), parcours natif.
