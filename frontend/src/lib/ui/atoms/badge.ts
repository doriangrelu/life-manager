/** Texte d'un badge de nombre : « 99+ » au-delà de 99. */
export function badgeText(count: number): string {
  return count > 99 ? '99+' : String(count)
}
