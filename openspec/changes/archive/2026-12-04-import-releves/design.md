## Réponses de Dorian (04/12)

« Oui à tout, suis tes recommandations » : virements internes, épargne et retraits ignorés par défaut ; rentrées importées si « Rentrées et bilan » est activé, avoir = rentrée « Remboursement » ; payeur = un membre (compte joint plus tard) ; rapprochement même montant à 4 jours près ; une version v0.17.0.
En plus : **un salaire doit être rapproché d'une rentrée récurrente proche, et Dorian confirme l'association**.

## Décisions

### Tout dans le domaine `budget`

L'import crée des dépenses et des rentrées et doit voir celles qui existent déjà (rapprochement) : il vit dans `budget`, sans nouveau schéma.

- **Lecture du fichier** : port `StatementReader`, deux adaptateurs (`infrastructure/out/statement`).
  - **OFX 1.x** (SGML, Windows-1252) : un bloc `STMTTRN` par opération.
  - **CSV de la banque** : Windows-1252, `;`, libellé multiligne entre guillemets.
  - **Résultat commun** : une liste de `BankLine` (empreinte, date, montant signé en centimes, type d'opération, marchand nettoyé). Le fichier n'est jamais écrit sur le disque.
- **Empreinte** (idempotence) :
  - OFX : `ofx:` + hachage du compte + `FITID` ;
  - CSV : `csv:` + hachage (compte, date, montant, libellé normalisé, rang parmi les opérations identiques du jour).
  - Un même relevé importé une fois en OFX et une fois en CSV donne deux empreintes différentes. Le rapprochement par montant marque alors ces lignes « déjà dans le budget ».
- **Table `bank_operation`** : foyer, empreinte (unique par foyer), statut `IMPORTED` / `IGNORED` / `MATCHED`, dépense ou rentrée liée, date. Ni libellé ni référence bancaire.
- **Table `category_rule`** : foyer, sens, clé marchand, catégorie. Mise à jour à chaque validation, la dernière catégorie choisie l'emporte.

### Prévisualisation (`POST /statements/preview`, multipart) puis validation (`POST /statements/import`)

**La prévisualisation n'enregistre rien.** Pour chaque ligne :
- **déjà vue** (empreinte connue) : comptée, non renvoyée ;
- **décision proposée**, dans cet ordre :
  1. **ignorée** : virement dont le libellé contient le nom du titulaire, souscription d'épargne, retrait ;
  2. **rapprochée** : dépense (ou rentrée) de même montant à 4 jours près, pas encore liée à une opération ;
  3. **à confirmer** : rentrée venant d'une rentrée récurrente à 7 jours près et à 25 % près du montant ;
  4. **à importer**, avec la catégorie trouvée par la règle du marchand (sinon vide, « À classer »).
- **Avoir** : catégorie de rentrée « Remboursement » proposée.

**La validation** reçoit les lignes et la décision de Dorian :
- `IMPORT` : crée la dépense ou la rentrée ;
- `IGNORE` : enregistre seulement la ligne, pour qu'elle ne revienne pas ;
- `MATCH` : relie la ligne à une dépense ou rentrée existante. Une rentrée récurrente rapprochée à 25 % près prend le montant réel du relevé ;
- `LINK_RECURRING` : la rentrée arrivera par l'échéance que la PWA vient de confirmer.

Une empreinte déjà enregistrée est ignorée : un double envoi ne crée rien. Tout se fait en une transaction.

### Rentrées récurrentes (association demandée par Dorian)

Deux cas :
- **Échéance fixe déjà payée** : la rentrée existe dans le budget. Le serveur la propose (« à confirmer »). Si tu acceptes, la ligne y est reliée et son montant devient celui du relevé.
- **Échéance variable en attente du montant** : aucune rentrée n'existe encore. La PWA lit les échéances ouvertes (`/charges/forecast`) et propose l'association. Si tu acceptes, elle confirme l'échéance avec le montant du relevé (la rentrée arrive par l'événement habituel), puis la ligne est enregistrée en `LINK_RECURRING`.

Une question non tranchée bloque le bouton « Importer » (« 1 question à trancher »).

### PWA

- **Point d'entrée** : bouton « Importer un relevé » dans le menu du Budget. On choisit le fichier et « Compte de » (membre, toi par défaut ; son nom sert à repérer les virements internes).
- **Écran « À valider »**, en plein écran sur mobile, par mois. Filtres : À importer, À confirmer, Déjà dans le budget, Ignorées.
  - Ligne : date, libellé, montant (rouge ou vert), catégorie modifiable en un toucher, case à cocher.
  - Résumé en haut : « 42 à importer · 3 déjà dans le budget · 120 déjà importées ».
- **Rentrées** : si « Rentrées et bilan » est désactivé, les rentrées sont ignorées d'office (masquées).
