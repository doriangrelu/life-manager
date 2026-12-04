// Recherche et filtre des opérations du mois : texte sans accents ni majuscules, montant, catégorie.

/** Ce que la recherche sait d'une opération. */
export interface Searchable {
  /** Libellé, catégorie, personnes… */
  texts: string[]
  amountCents: number
  categoryId: string
}

export interface SearchCriteria {
  query: string
  /** null = toutes les catégories. */
  categoryId: string | null
}

/** « Électricité » → « electricite » : comparaison sans accents ni majuscules. */
export function normalize(text: string): string {
  return text
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLocaleLowerCase('fr')
    .trim()
}

// « 29 », « 29,9 », « 29,99 » ou « 29.99 ».
const AMOUNT = /^(\d+)(?:[.,](\d{1,2}))?$/

/** « 29,99 » vaut exactement 29,99 € ; « 29 » vaut tout montant de 29,00 € à 29,99 €. */
export function matchesAmount(token: string, amountCents: number): boolean {
  const parts = AMOUNT.exec(token)
  if (!parts) {
    return false
  }
  const euros = Number(parts[1])
  if (parts[2] === undefined) {
    return Math.floor(amountCents / 100) === euros
  }
  return amountCents === euros * 100 + Number(parts[2].padEnd(2, '0'))
}

/** Chaque mot tapé doit se retrouver dans un des textes ou dans le montant. */
export function matches(item: Searchable, criteria: SearchCriteria): boolean {
  if (criteria.categoryId && item.categoryId !== criteria.categoryId) {
    return false
  }
  const texts = item.texts.map(normalize)
  return normalize(criteria.query)
    .split(/\s+/)
    .filter((token) => token.length > 0)
    .every((token) => matchesAmount(token, item.amountCents) || texts.some((text) => text.includes(token)))
}

/** Un filtre est-il actif ? */
export function isFiltering(criteria: SearchCriteria): boolean {
  return criteria.categoryId !== null || normalize(criteria.query).length > 0
}
