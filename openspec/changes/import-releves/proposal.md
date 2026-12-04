## Pourquoi

Demande de Dorian (2026-12-04) : ne plus ressaisir à la main les dépenses et les rentrées qui figurent déjà sur le relevé de compte. Sa banque exporte la période de son choix en **OFX**, en **CSV** et en Excel. Les exports se chevaucheront : une opération déjà importée ne doit **jamais** l'être deux fois.

Choix déjà faits avec Dorian : **pas d'IA payante** (« 15 centimes par relevé, ça fait mal »). La catégorie est proposée par des règles qui apprennent de ses propres choix, gratuitement, et rien ne sort du serveur. Une IA pourra venir plus tard pour les seuls libellés inconnus, si le besoin se confirme.

C'est le lot 10a de la feuille de route (« import de relevés avec rapprochement automatique »). La catégorisation par IA et l'analyse des dépenses restent pour plus tard.

## Ce que je propose (à valider)

### Formats acceptés

- **OFX, recommandé** : format bancaire standard. Chaque opération porte un identifiant attribué par la banque (`FITID`), stable d'un export à l'autre. L'idempotence est donc exacte : même identifiant, même opération. L'export de la banque de Dorian (vu le 04/12) :
  - **version** : OFX 1.02 au format SGML, encodage Windows-1252, compte dans `BANKACCTFROM/ACCTID` ;
  - **opérations** : chacune dans un bloc `STMTTRN`, avec `DTPOSTED` (date au format AAAAMMJJ), `TRNAMT` (montant signé, avec un point décimal), `FITID`, `NAME` (le marchand) et `MEMO` (type d'opération puis détail) ;
  - **type d'opération** : `TRNTYPE` vaut toujours `OTHER`, donc on le lit au début de `MEMO` (« Paiement par carte », « Prélèvement »…) ;
  - **nom du marchand** : contrairement au CSV, le nom propre ajouté par la banque (« … - Intermarché ») manque sur les paiements par carte. La règle se base alors sur le marchand brut (« DELVIL SA VENELLES ») et apprend tout autant.
  - À vérifier avec deux exports qui se chevauchent : que `FITID` ne change pas d'un export à l'autre.
- **CSV de la banque**, en secours :
  - **Format de fichier** : encodage Windows-1252, séparateur `;`, quelques lignes d'en-tête (titulaire, solde) à sauter jusqu'à la ligne `Date d'opération;Libellé;Débit euros;Crédit euros;`.
  - **Libellé** : il tient sur plusieurs lignes. La 1re donne le type d'opération (paiement par carte, prélèvement, virement émis ou reçu, retrait, chèque, avoir, cotisation, souscription). Les suivantes donnent le détail.
  - **Montants** : au format français (`1 870,00`).
  - **Pas d'identifiant** : l'opération est reconnue par une empreinte (voir plus bas).
- **Excel : non**, il n'apporte rien de plus que le CSV.

### Le parcours (mobile d'abord)

1. Budget → **« Importer un relevé »**. On choisit le fichier et **qui tient ce compte** (toi par défaut) : c'est le payeur des dépenses importées, pour tout le foyer (Commun).
2. **Écran « À valider »**, ligne par ligne, groupé par mois :
   - **À importer** (cochée) : la catégorie est proposée, modifiable d'un toucher.
   - **Déjà dans le budget** (décochée) : une dépense de même montant existe à quelques jours près (échéance d'un récurrent, coût d'entretien, saisie à la main). On voit laquelle.
   - **Déjà importée** (masquée, et comptée) : l'opération vient d'un import précédent.
   - **Ignorée par défaut** (décochée, voir les questions) : virements entre tes propres comptes, retraits d'espèces, épargne.
3. **« Importer »** : les lignes cochées deviennent des dépenses et des rentrées normales. Les catégories choisies sont retenues pour la fois suivante.

Rien n'entre dans le budget sans cette validation. Les doublons se règlent par le marquage automatique de l'écran, et en un toucher si besoin.

### Idempotence (exports qui se chevauchent)

- **OFX** : la clé est `FITID` avec le compte (`ACCTID` haché).
- **CSV** : la clé est une empreinte = compte + date + montant + libellé normalisé + **rang** parmi les opérations identiques du même jour.
  - **Pourquoi le rang** : deux cafés à 2,00 € le même jour chez le même commerçant sont deux vraies opérations.
  - **Condition** : un export contient toujours des journées entières, ce que fait la banque.
- Chaque opération vue est enregistrée une fois pour toutes, **qu'elle ait été importée, ignorée ou rapprochée**. Ignorée une fois, elle ne revient pas.
- On ne garde que l'empreinte et le lien vers la dépense créée. Ni le fichier, ni le libellé brut, ni les références SEPA ne sont conservés après la validation.

### Catégorie proposée (sans IA)

- **Nettoyage du libellé** :
  - on retire le n° de carte, les dates, les références de prélèvement et les codes SEPA ;
  - on garde le nom propre ajouté par la banque quand il existe (« … - Intermarché »), sinon le marchand (« AMAZON PAYMENTS »).
- **Règles apprises** : quand tu valides « intermarché » en Courses, la règle est retenue pour tout le foyer. Une correction remplace la règle.
- **Quelques règles de départ**, modifiables : par type d'opération (cotisation bancaire → Banque), et une courte liste de grands noms (supermarchés, opérateurs, carburant).
- **Sans règle** : « À classer », à choisir à la main. C'est le cas des prélèvements PayPal, dont le relevé ne donne pas le marchand.

## Questions pour Dorian

1. **Virements entre tes comptes** (vers ou depuis un compte à ton nom ou joint) : ignorés par défaut ? Ce n'est ni une dépense ni une rentrée, juste de l'argent qui change de compte. *Recommandé : oui.*
2. **Épargne** (souscription à un placement) **et retraits d'espèces** : ignorés par défaut ? Ou bien une dépense « Espèces » pour les retraits ? *Recommandé : ignorer les deux. L'épargne est déjà le résultat positif du Bilan, et l'espèce dépensée se saisit à la main si tu le souhaites.*
3. **Rentrées** (salaire, remboursements de santé, avoirs) : importées comme rentrées si l'option « Rentrées et bilan » est activée, sinon ignorées ? Et un **avoir** (remboursement d'un achat) devient une rentrée « Remboursement » ? *Recommandé : oui aux deux.*
4. **Compte joint** : faut-il gérer dès maintenant un relevé dont le payeur est « Commun » ? Aujourd'hui une dépense est toujours payée par un membre. *Recommandé : plus tard. Pour l'instant on choisit un membre.*
5. **Rapprochement « déjà dans le budget »** : même montant, à 4 jours près, ça te convient ?
6. **Découpage** : une version v0.17.0 (OFX + CSV + écran de validation + règles) ?

## Impact (si validé)

- **Domaine `budget`** (il crée les dépenses et voit celles qui existent déjà, pour le rapprochement) :
  - lecture d'un relevé en mémoire, sans stockage du fichier ;
  - tables `imported_operation` (empreinte unique par foyer et compte, statut, lien vers la dépense ou la rentrée) et `category_rule` ;
  - un use case de prévisualisation et un use case de validation.
- **Bibliothèque** : lecture OFX par une librairie connue si elle existe pour le natif, sinon un petit lecteur (le format SGML d'OFX 1.x est simple).
- **PWA** : bouton d'import, écran « À valider ».
- **Confidentialité** : la page Confidentialité précise que le fichier n'est pas conservé.
- **Tests** : l'exemple de relevé utilisé dans les tests sera **fictif** (même format, fausses opérations). Ton vrai relevé ne va ni dans le dépôt ni dans les tests.
