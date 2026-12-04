// Classement des dépenses : textes des propositions de l'appli et taux de réussite des imports.

import type { CategoryGuess, Confidence, ImportFeedback } from './api/types'

/** Nom court d'un niveau de confiance ; null quand rien n'est proposé. */
export function confidenceLabel(confidence: Confidence): string | null {
  switch (confidence) {
    case 'SURE':
      return 'Sûre'
    case 'LIKELY':
      return 'Probable'
    case 'CHECK':
      return 'À vérifier'
    default:
      return null
  }
}

/**
 * Pourquoi l'appli propose cette catégorie, ex. « 12 opérations avec « boulangerie » en Courses ».
 * Règle apprise : « Règle apprise pour ce commerçant » ; règle de départ : « Commerçant connu ».
 */
export function guessReason(guess: CategoryGuess, categoryName: string): string | null {
  if (!guess.categoryId) {
    return null
  }
  if (guess.confidence === 'SURE') {
    return `Règle apprise : ${categoryName}`
  }
  if (!guess.word) {
    return null
  }
  if (guess.examples === 0) {
    return `« ${guess.word} » : souvent ${categoryName}`
  }
  const s = guess.examples > 1 ? 's' : ''
  return `${guess.examples} opération${s} avec « ${guess.word} » en ${categoryName}`
}

/** Part des propositions gardées sur tous les imports listés, en pour cent entier ; null sans import. */
export function overallPercent(imports: ImportFeedback[]): number | null {
  const proposed = imports.reduce((sum, i) => sum + i.proposed, 0)
  if (proposed === 0) {
    return null
  }
  const accepted = imports.reduce((sum, i) => sum + i.accepted, 0)
  return Math.round((accepted * 100) / proposed)
}

/** Recherche sans accents ni majuscules dans un nom de commerçant. */
export function matchesMerchant(name: string, query: string): boolean {
  const plain = (text: string) =>
    text
      .normalize('NFD')
      .replace(/[̀-ͯ]/g, '')
      .toLocaleLowerCase('fr')
  return plain(name).includes(plain(query.trim()))
}
