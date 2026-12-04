// Type d'appareil, pour adapter l'ergonomie (sans détecter le modèle).

/**
 * Écran tactile principal (téléphone, tablette) : on n'y place pas le focus d'office dans un champ,
 * car le clavier qui s'ouvre fait défiler la page (iPhone) et cache le haut de la fenêtre.
 */
export function isTouchScreen(): boolean {
  return typeof window !== 'undefined' && window.matchMedia?.('(pointer: coarse)').matches === true
}
