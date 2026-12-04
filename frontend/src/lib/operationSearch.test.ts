import { describe, expect, it } from 'vitest'
import { isFiltering, matches, matchesAmount, normalize, type Searchable } from './operationSearch'

const item: Searchable = { texts: ['Électricité EDF', 'Logement', 'Dorian'], amountCents: 2999, categoryId: 'logement' }
const all = (query: string) => ({ query, categoryId: null })

describe('recherche des opérations', () => {
  it('ignore accents et majuscules', () => {
    expect(normalize('  Électricité ')).toBe('electricite')
    expect(matches(item, all('ELECTRI'))).toBe(true)
    expect(matches(item, all('logement dorian'))).toBe(true)
    expect(matches(item, all('logement alice'))).toBe(false)
  })

  it('reconnaît un montant exact ou en euros entiers', () => {
    expect(matchesAmount('29,99', 2999)).toBe(true)
    expect(matchesAmount('29.99', 2999)).toBe(true)
    expect(matchesAmount('29,9', 2990)).toBe(true)
    expect(matchesAmount('29,99', 2990)).toBe(false)
    expect(matchesAmount('29', 2999)).toBe(true)
    expect(matchesAmount('29', 3000)).toBe(false)
    expect(matchesAmount('edf', 2999)).toBe(false)
  })

  it('filtre par catégorie, avec ou sans texte', () => {
    expect(matches(item, { query: '', categoryId: 'logement' })).toBe(true)
    expect(matches(item, { query: 'edf', categoryId: 'courses' })).toBe(false)
  })

  it('dit si un filtre est actif', () => {
    expect(isFiltering(all('  '))).toBe(false)
    expect(isFiltering(all('edf'))).toBe(true)
    expect(isFiltering({ query: '', categoryId: 'c' })).toBe(true)
  })
})
