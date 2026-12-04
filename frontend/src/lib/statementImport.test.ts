import { describe, expect, it } from 'vitest'
import type { ForecastItem, StatementLine } from './api/types'
import {
  applyToMerchant,
  filterOf,
  initialRows,
  isDoubtful,
  occurrencesToConfirm,
  pendingQuestions,
  sameMerchantRows,
  toImportLine,
} from './statementImport'

const line = (over: Partial<StatementLine>): StatementLine => ({
  fingerprint: 'fp',
  date: '2026-11-24',
  amountCents: -1787,
  kind: 'CARD',
  label: 'Intermarché',
  merchantKey: 'intermarche',
  decision: 'IMPORT',
  reason: null,
  categoryId: 'courses',
  newCategoryName: null,
  match: null,
  confidence: 'SURE',
  guess: null,
  ...over,
})

const salaryDue: ForecastItem = {
  occurrenceId: 'occ',
  chargeId: 'salaire',
  name: 'Salaire',
  dueOn: '2026-11-25',
  expectedCents: 300000,
  status: 'TO_CONFIRM',
  direction: 'INCOME',
  budgetCategoryId: 'cat',
}

describe('lignes à valider', () => {
  it('importe, rapproche ou ignore selon la proposition', () => {
    const rows = initialRows(
      [line({}), line({ decision: 'MATCH', match: { type: 'EXPENSE', id: 'e1', amountCents: 1787, date: '2026-11-23', label: null, recurring: false } }), line({ decision: 'IGNORE', reason: 'SAVING' })],
      [],
      true,
    )
    expect(rows.map(filterOf)).toEqual(['todo', 'matched', 'ignored'])
    expect(rows.map((r) => toImportLine(r)?.decision)).toEqual(['IMPORT', 'MATCH', 'IGNORE'])
  })

  it('demande si un salaire est la rentrée récurrente en attente, et bloque tant que ce n\'est pas tranché', () => {
    const rows = initialRows([line({ amountCents: 306272, decision: 'IMPORT', categoryId: null })], [salaryDue], true)
    expect(rows[0].question?.kind).toBe('OPEN')
    expect(pendingQuestions(rows)).toBe(1)

    rows[0].answer = true
    expect(pendingQuestions(rows)).toBe(0)
    expect(toImportLine(rows[0])?.decision).toBe('LINK_RECURRING')
    expect(occurrencesToConfirm(rows)).toEqual([{ occurrence: salaryDue, amountCents: 306272 }])

    rows[0].answer = false
    rows[0].selected = true
    expect(toImportLine(rows[0])).toMatchObject({ decision: 'IMPORT', newCategoryName: 'Autre' })
  })

  it('associe une rentrée récurrente déjà payée proposée par le serveur', () => {
    const match = { type: 'INCOME' as const, id: 'i1', amountCents: 305000, date: '2026-11-22', label: null, recurring: true }
    const rows = initialRows([line({ amountCents: 306272, decision: 'CONFIRM', match })], [], true)
    rows[0].answer = true
    expect(toImportLine(rows[0])).toMatchObject({ decision: 'MATCH', matchId: 'i1' })
  })

  it('masque les rentrées sans suivi des rentrées : rien n\'est envoyé', () => {
    const rows = initialRows([line({ amountCents: 5000 })], [salaryDue], false)
    expect(rows[0].hidden).toBe(true)
    expect(toImportLine(rows[0])).toBeNull()
  })
})

describe('classement à l\'import', () => {
  it('repère les propositions à vérifier tant qu\'on n\'y touche pas', () => {
    const rows = initialRows([line({ confidence: 'CHECK' }), line({ fingerprint: 'b' })], [], true)
    expect(rows.map(isDoubtful)).toEqual([true, false])
    rows[0].categoryId = 'loisirs'
    expect(isDoubtful(rows[0])).toBe(false)
  })

  it('envoie ce que l\'appli proposait, pour le taux de réussite', () => {
    const rows = initialRows([line({ confidence: 'LIKELY' })], [], true)
    rows[0].categoryId = 'loisirs'
    expect(toImportLine(rows[0])).toMatchObject({ categoryId: 'loisirs', proposedCategoryId: 'courses', confidence: 'LIKELY' })
  })

  it('applique un choix aux autres opérations du même commerçant', () => {
    const rows = initialRows(
      [line({ fingerprint: 'a' }), line({ fingerprint: 'b' }), line({ fingerprint: 'c', merchantKey: 'picard' })],
      [],
      true,
    )
    rows[0].categoryId = 'loisirs'
    expect(sameMerchantRows(rows, rows[0])).toEqual([rows[1]])
    expect(applyToMerchant(rows, rows[0])).toBe(1)
    expect(rows.map((r) => r.categoryId)).toEqual(['loisirs', 'loisirs', 'courses'])
  })
})
