## Pourquoi

Retour de Dorian (2026-12-04, iPhone 16) : à l'ouverture de « Nouvelle saisie », le focus se place sur le montant, le clavier s'ouvre et l'iPhone fait défiler la page : le haut de la fenêtre est caché, il faut remonter à la main, et la page glisse aussi à l'horizontale. Joli mais pas pratique.

## Ce qui change (v0.16.1, PWA seule, sans changement de spécification)

- Sur écran tactile, aucune fenêtre ne place plus le focus dans un champ à l'ouverture : elle s'ouvre toujours sur son haut, clavier fermé. Un toucher sur le montant suffit pour saisir. Au clavier et à la souris (ordinateur), rien ne change : le montant reste prêt à la saisie.
- « Saisir une autre dépense » sur écran tactile : le formulaire repart en haut et le clavier se referme (la confirmation reste visible).
- Fenêtre ouverte : la page derrière ne défile plus, et la fenêtre ne défile que verticalement (plus de glissement horizontal).

## Impact

- `ui/molecules/Modal.svelte`, `components/budget/ExpenseForm.svelte`, nouveau `lib/device.ts` (`isTouchScreen`). Toutes les fenêtres en profitent (véhicule, projet, rappel…).
