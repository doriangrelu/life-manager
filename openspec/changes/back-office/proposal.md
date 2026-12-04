## Why

Dorian administre seul Life Manager, sans aucun écran pour le faire. Pour voir qui a un compte, quels foyers existent ou bloquer un compte, il doit passer par la console Keycloak et par la base de données. Il demande un **back-office** qui couvre toute l'application et permet de :

- voir les comptes de connexion du realm `life-manager` ;
- voir les foyers de chaque compte ;
- désactiver un compte (et le réactiver) ;
- supprimer un foyer.

## What Changes

- **Rôle d'administrateur** : un rôle de realm Keycloak `app-admin`, que Dorian donne lui-même à son compte dans la console. L'API lit les rôles dans la réponse d'introspection (`realm_access.roles`, aujourd'hui ignorés par `Introspection`) et les transmet à Micronaut Security. Les routes d'administration sont protégées par `@Secured("app-admin")` : tout autre compte reçoit **403**.
- **Routes `/api/admin/**`** (lecture seule sauf mention) :
  - `GET /api/admin/accounts` : comptes Keycloak (identifiant, e-mail, nom, actif ou non, date de création, dernière connexion si disponible), avec recherche et pagination ;
  - `POST /api/admin/accounts/{id}/disable` et `/enable` : désactive ou réactive le compte dans Keycloak ; la désactivation ferme aussi ses sessions ouvertes et vide le cache d'introspection de l'API ;
  - `GET /api/admin/households` : tous les foyers (nom, date de création, propriétaire, membres) ;
  - `DELETE /api/admin/households/{id}` avec `{confirmName}` : supprime le foyer par le **flux existant** (`HouseholdDeletedV1` → chaque domaine efface ses données), jamais par du SQL direct ;
  - `GET /api/admin/journal` : journal des actions d'administration.
- **Rangement du code**, dans le respect de `docs/architecture.md` (domaines séparés, aucun domaine ne lit le schéma d'un autre) :
  - les comptes restent dans `identity` (nouveaux use cases `ListLoginAccounts`, `DisableLoginAccount`, `EnableLoginAccount` ; le port `LoginAccounts` gagne `list`, `disable`, `enable`) ;
  - les foyers restent dans `household` (`ListAllHouseholds`, `DeleteHouseholdAsAdmin` : même agrégat, même événement, sans le contrôle « propriétaire ») ;
  - un nouveau petit domaine `admin` ne porte **que le journal** : il écoute les événements de contrat `AccountDisabledV1`, `AccountEnabledV1` (identity) et `HouseholdDeletedV1` (enrichi d'un champ facultatif `deletedBy` et `byAdmin`), et les range dans sa table `admin.action_log`. Il n'appelle aucun autre domaine.
  - La correspondance « compte → foyers » se fait **dans la PWA**, à partir des deux listes : aucun domaine n'a besoin des données de l'autre.
- **Écran** : section cachée **« Administration »** de la PWA (`#/admin`), visible seulement si `whoami` renvoie le rôle `app-admin`. Trois onglets : Comptes (avec leurs foyers), Foyers, Journal. Mobile d'abord.
- **Garde-fous** :
  - suppression d'un foyer : nom du foyer à retaper (comme aujourd'hui) ;
  - désactivation : confirmation avec l'e-mail du compte affiché ;
  - un admin ne peut ni se désactiver lui-même ni retirer son rôle (refus **409** côté API, bouton absent côté PWA) ;
  - chaque action réussie est inscrite au journal (qui, quoi, sur quoi, quand) ;
  - aucun secret n'est jamais renvoyé : l'API garde le secret du compte de service, la PWA ne parle qu'à l'API.
- **Keycloak (réglage par Dorian dans la console, une fois en prod)** : créer le rôle `app-admin` et se l'attribuer ; ajouter au compte de service du client `life-manager-api` le rôle `view-users` de `realm-management` (il n'a que `manage-users`, qui ne permet pas de **lister** les comptes) ; vérifier que les rôles du realm figurent bien dans la réponse d'introspection (portée `roles`). Le realm de dev du dépôt est mis à jour de la même façon.
- **Tests** : test de cloisonnement qui balaie toutes les routes `/api/admin/**` avec un compte non admin (403) et sans jeton (401) ; tests d'intégration de la suppression d'un foyer par l'admin (plus aucune ligne dans aucun schéma) ; refus de se désactiver soi-même ; parcours natif étendu.

## Questions à trancher

> **Réponse de Dorian (04/12) : « Oui à tout, suis tes recommandations ».** Toutes les recommandations ci-dessous sont retenues.

1. **Où vit le back-office ?**
   - **(A, recommandé)** section cachée de la PWA, protégée par le rôle `app-admin` lu par l'API. Rien de neuf à héberger, même connexion, même design ; la sécurité repose sur l'API (403), pas sur le fait de cacher l'écran.
   - (B) petite appli séparée sur un sous-domaine (`admin.dorian-grelu.fr`) derrière oauth2-proxy + realm `infra`, comme Dozzle. Double barrière, mais une appli, une image et une route Caddy de plus à maintenir, et l'API doit quand même faire confiance à un second realm.
2. **Qui est admin ?** Rôle de realm `app-admin` (recommandé), plutôt qu'un groupe ou une liste d'e-mails dans la configuration. D'accord ?
3. **Désactiver un compte** : est-ce qu'on ferme aussi ses sessions en cours (recommandé : oui, sinon il garde l'accès jusqu'à l'expiration de son jeton) ? Et faut-il pouvoir **réactiver** (recommandé : oui) ?
4. **Supprimer un foyer** : faut-il prévenir les membres d'une façon ou d'une autre ? Sans e-mails (lot 6b), je propose : rien, ils retombent sur l'écran « pas de foyer » à leur prochaine visite, comme après une suppression par le propriétaire.
5. **Contenu de la liste des comptes** : identifiant, e-mail, nom, actif, date de création. La date de dernière connexion demande d'activer les événements de connexion dans Keycloak : on la laisse de côté (recommandé) ?
6. **Journal** : gardé combien de temps ? Je propose sans limite (quelques lignes par mois).
7. **Hors de ce lot** (à confirmer) : supprimer un compte depuis le back-office, modifier un foyer (renommer, changer de propriétaire), voir le contenu d'un foyer (dépenses…). Je recommande de ne **pas** montrer le contenu des foyers : le back-office ne voit que les comptes et les foyers, jamais les données personnelles.
8. **Version** : une seule version **v0.21.0** (après la v0.20.0 « classement » en cours).

## Capabilities

### New Capabilities

- `administration` : back-office réservé au rôle `app-admin` (comptes, foyers, journal).

### Modified Capabilities

- `foyer` : suppression d'un foyer par un administrateur, par le même flux que la suppression par le propriétaire.

## Impact

- Backend : `platform` (rôles lus à l'introspection), `identity` (liste, désactivation, réactivation), `household` (liste globale, suppression par l'admin, champ facultatif dans `HouseholdDeletedV1`), nouveau domaine `admin` avec son schéma (`admin`, migration V1) → `add-domain-schema.sh admin` sur le VPS avant le déploiement.
- PWA : section `admin`, `lib/adminApi.ts`, composants `components/admin/*`.
- Keycloak : rôle `app-admin`, rôle `view-users` pour le compte de service (réglages faits par Dorian).
- Aucun changement pour les utilisateurs qui ne sont pas admin.
