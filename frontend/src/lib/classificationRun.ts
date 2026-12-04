// Classement à la chaîne : ordre de la file des commerçants, et état à remettre pour annuler un choix.
// Fonctions pures (testées) ; l'écran est dans components/classification/ClassificationRun.svelte.

import type { ClassificationGroup, LearnedRule } from './api/types'

/** État d'avant un classement (voir undoClassification). */
export interface UndoStep {
  group: ClassificationGroup
  expenseIds: string[]
  categoryId: string
  toReview: boolean
  previousRule: string | null
}

// Probables d'abord (sûres comprises), puis à vérifier, puis sans proposition.
function rank(group: ClassificationGroup): number {
  if (group.toReview || group.guess.confidence === 'CHECK') {
    return 1
  }
  return group.guess.confidence === 'NONE' ? 2 : 0
}

/** File du classement à la chaîne : par niveau de proposition, puis du commerçant le plus fréquent au moins fréquent. */
export function runOrder(groups: ClassificationGroup[]): ClassificationGroup[] {
  return [...groups].sort(
    (a, b) => rank(a) - rank(b) || b.count - a.count || b.totalCents - a.totalCents || a.key.localeCompare(b.key),
  )
}

/** « Passer » : le premier commerçant revient en fin de file. */
export function skipFirst<T>(queue: T[]): T[] {
  return queue.length < 2 ? queue : [...queue.slice(1), queue[0]]
}

/** État à remettre si le classement de ce commerçant est annulé. */
export function undoStepFor(group: ClassificationGroup, rules: LearnedRule[]): UndoStep {
  return {
    group,
    expenseIds: group.expenseIds,
    categoryId: group.categoryId,
    toReview: group.toReview,
    previousRule: rules.find((rule) => rule.key === group.key)?.categoryId ?? null,
  }
}

/** Catégories proposées en boutons sous la proposition : alternatives connues et encore actives, sans la proposition. */
export function quickChoices(group: ClassificationGroup, activeIds: Set<string>, proposed: string | null): string[] {
  return group.alternatives.filter((id) => id !== proposed && activeIds.has(id)).slice(0, 4)
}
