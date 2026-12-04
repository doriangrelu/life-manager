import { describe, expect, it } from 'vitest'
import type { ClassificationGroup, Confidence } from './api/types'
import { quickChoices, runOrder, skipFirst, undoStepFor } from './classificationRun'

function group(key: string, confidence: Confidence, count: number, extra: Partial<ClassificationGroup> = {}) {
  return {
    key,
    label: null,
    count,
    totalCents: count * 100,
    lastDay: '2026-12-01',
    toReview: false,
    categoryId: 'autre',
    guess: { categoryId: confidence === 'NONE' ? null : 'courses', confidence, percent: 80, word: null, examples: 0 },
    family: null,
    alternatives: ['loisirs', 'courses', 'sante'],
    monthly: false,
    expenseIds: [`${key}-1`],
    ...extra,
  } satisfies ClassificationGroup
}

describe('classement à la chaîne', () => {
  it('présente les probables, puis les « à vérifier », puis le reste, du plus fréquent au moins fréquent', () => {
    const queue = runOrder([
      group('rien', 'NONE', 9),
      group('doute', 'CHECK', 1),
      group('import', 'SURE', 2, { toReview: true }),
      group('petit', 'LIKELY', 1),
      group('gros', 'LIKELY', 5),
    ])
    expect(queue.map((g) => g.key)).toEqual(['gros', 'petit', 'import', 'doute', 'rien'])
  })

  it('« Passer » renvoie le commerçant en fin de file', () => {
    expect(skipFirst(['a', 'b', 'c'])).toEqual(['b', 'c', 'a'])
    expect(skipFirst(['a'])).toEqual(['a'])
  })

  it("garde l'état d'avant pour annuler, règle comprise", () => {
    const g = group('cafe', 'CHECK', 2, { toReview: true, categoryId: 'loisirs' })
    expect(undoStepFor(g, [{ key: 'cafe', categoryId: 'courses' }])).toMatchObject({
      categoryId: 'loisirs',
      toReview: true,
      previousRule: 'courses',
      expenseIds: ['cafe-1'],
    })
    expect(undoStepFor(g, []).previousRule).toBeNull()
  })

  it('propose en boutons les autres catégories encore actives, sans la proposition', () => {
    const g = group('cafe', 'LIKELY', 1)
    expect(quickChoices(g, new Set(['loisirs', 'courses']), 'courses')).toEqual(['loisirs'])
  })
})
