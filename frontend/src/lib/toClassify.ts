// Badge du sous-onglet « Classement » : nombre de dépenses à classer du foyer ouvert.

import { writable } from 'svelte/store'
import { countToClassify } from './api/budgetApi'

export const toClassifyCount = writable(0)

/** Relit le nombre ; une erreur laisse le badge tel quel (il n'empêche rien). */
export async function refreshToClassify(householdId: string): Promise<void> {
  try {
    toClassifyCount.set((await countToClassify(householdId)).count)
  } catch {
    // badge inchangé
  }
}
