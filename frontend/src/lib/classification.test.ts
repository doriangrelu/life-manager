import { describe, expect, it } from 'vitest'
import type { CategoryGuess } from './api/types'
import { confidenceLabel, guessReason, matchesMerchant, overallPercent } from './classification'

const guess = (over: Partial<CategoryGuess>): CategoryGuess => ({
  categoryId: 'courses',
  confidence: 'LIKELY',
  percent: 88,
  word: 'boulangerie',
  examples: 12,
  ...over,
})

describe('propositions de catégorie', () => {
  it('explique la proposition du modèle', () => {
    expect(guessReason(guess({}), 'Courses')).toBe('12 opérations avec « boulangerie » en Courses')
    expect(guessReason(guess({ examples: 1, confidence: 'CHECK' }), 'Courses')).toBe(
      '1 opération avec « boulangerie » en Courses',
    )
  })

  it('distingue règle apprise, règle de départ et absence de proposition', () => {
    expect(guessReason(guess({ confidence: 'SURE', word: null, examples: 0 }), 'Loisirs')).toBe('Règle apprise : Loisirs')
    expect(guessReason(guess({ word: 'lidl', examples: 0 }), 'Courses')).toBe('« lidl » : souvent Courses')
    expect(guessReason(guess({ categoryId: null, confidence: 'NONE' }), 'x')).toBeNull()
    expect(confidenceLabel('CHECK')).toBe('À vérifier')
    expect(confidenceLabel('NONE')).toBeNull()
  })

  it('calcule le taux de propositions gardées', () => {
    expect(overallPercent([])).toBeNull()
    expect(
      overallPercent([
        { importedAt: 'a', proposed: 50, accepted: 40, percent: 80 },
        { importedAt: 'b', proposed: 10, accepted: 10, percent: 100 },
      ]),
    ).toBe(83)
  })

  it('cherche un commerçant sans accents ni majuscules', () => {
    expect(matchesMerchant('intermarche', ' Intermarché ')).toBe(true)
    expect(matchesMerchant('leroy merlin', 'castorama')).toBe(false)
  })
})
