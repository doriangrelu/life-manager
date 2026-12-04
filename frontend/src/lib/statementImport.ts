// Import de relevés côté PWA : état de chaque ligne à valider, questions sur les rentrées récurrentes,
// et décisions envoyées au serveur. Montants signés en centimes : négatif = dépense, positif = rentrée.

import type { ForecastItem, StatementImportLine, StatementLine, StatementMatch } from './api/types'

/** Rentrée qui ressemble à une rentrée récurrente : déjà payée (PAID) ou échéance encore ouverte (OPEN). */
export type Question = { kind: 'PAID'; match: StatementMatch } | { kind: 'OPEN'; occurrence: ForecastItem }

export interface Row {
  line: StatementLine
  /** Cochée : la ligne devient une dépense ou une rentrée. */
  selected: boolean
  categoryId: string | null
  newCategoryName: string | null
  question: Question | null
  /** Réponse à la question : oui = c'est bien cette rentrée récurrente. */
  answer: boolean | null
  /** Rentrée masquée quand le suivi des rentrées est désactivé : rien n'est envoyé, elle reviendra. */
  hidden: boolean
}

export type Filter = 'todo' | 'check' | 'matched' | 'ignored'

const RECURRING_DAYS = 7
const RECURRING_GAP = 0.25
const FALLBACK_CATEGORY = 'Autre'

/** Lignes prêtes à valider ; les échéances de rentrées ouvertes servent aux questions (une seule fois chacune). */
export function initialRows(lines: StatementLine[], openIncomes: ForecastItem[], incomeTracking: boolean): Row[] {
  const free = [...openIncomes]
  return lines.map((line) => {
    const credit = line.amountCents > 0
    const row: Row = {
      line,
      selected: line.decision === 'IMPORT',
      categoryId: line.categoryId,
      newCategoryName: line.newCategoryName,
      question: line.decision === 'CONFIRM' && line.match ? { kind: 'PAID', match: line.match } : null,
      answer: null,
      hidden: credit && !incomeTracking,
    }
    if (row.hidden) {
      row.selected = false
      row.question = null
    } else if (credit && line.decision === 'IMPORT') {
      const occurrence = takeOccurrence(line, free)
      if (occurrence) {
        row.question = { kind: 'OPEN', occurrence }
        row.selected = false
      }
    }
    return row
  })
}

/** Échéance de rentrée récurrente ouverte à 7 jours et 25 % près, la plus proche en montant. */
function takeOccurrence(line: StatementLine, free: ForecastItem[]): ForecastItem | null {
  const candidates = free
    .filter((o) => Math.abs(daysBetween(o.dueOn, line.date)) <= RECURRING_DAYS)
    .filter((o) => Math.abs(o.expectedCents - line.amountCents) <= RECURRING_GAP * line.amountCents)
    .sort((a, b) => Math.abs(a.expectedCents - line.amountCents) - Math.abs(b.expectedCents - line.amountCents))
  const found = candidates[0] ?? null
  if (found) {
    free.splice(free.indexOf(found), 1)
  }
  return found
}

function daysBetween(a: string, b: string): number {
  return (Date.parse(`${a}T00:00:00Z`) - Date.parse(`${b}T00:00:00Z`)) / 86_400_000
}

/** Échéances de rentrées encore ouvertes (à venir ou à confirmer), celles qu'on peut associer. */
export function openIncomeOccurrences(items: ForecastItem[]): ForecastItem[] {
  return items.filter((i) => i.direction === 'INCOME' && i.occurrenceId !== null && i.status !== 'PLANNED')
}

export function filterOf(row: Row): Filter {
  if (row.question || row.selected) {
    return 'todo'
  }
  return row.line.decision === 'MATCH' ? 'matched' : 'ignored'
}

/** Dépense à importer dont la catégorie proposée « à vérifier » n'a pas été touchée. */
export function isDoubtful(row: Row): boolean {
  const { line } = row
  return !row.hidden && row.selected && line.amountCents < 0 && line.confidence === 'CHECK' && row.categoryId === line.categoryId
}

/** Autres lignes à importer du même commerçant (même sens) qui n'ont pas la catégorie de cette ligne. */
export function sameMerchantRows(rows: Row[], row: Row): Row[] {
  const credit = row.line.amountCents > 0
  return rows.filter(
    (other) =>
      other !== row &&
      !other.hidden &&
      other.selected &&
      other.line.merchantKey === row.line.merchantKey &&
      other.line.amountCents > 0 === credit &&
      (other.categoryId !== row.categoryId || other.newCategoryName !== row.newCategoryName),
  )
}

/** Donne la catégorie de cette ligne aux autres lignes du même commerçant ; renvoie leur nombre. */
export function applyToMerchant(rows: Row[], row: Row): number {
  const others = sameMerchantRows(rows, row)
  for (const other of others) {
    other.categoryId = row.categoryId
    other.newCategoryName = row.newCategoryName
  }
  return others.length
}

/** Questions encore sans réponse : elles bloquent l'import. */
export function pendingQuestions(rows: Row[]): number {
  return rows.filter((r) => !r.hidden && r.question && r.answer === null).length
}

/** Décision envoyée au serveur ; null pour une ligne masquée (rien n'est enregistré, elle reviendra). */
export function toImportLine(row: Row): StatementImportLine | null {
  if (row.hidden) {
    return null
  }
  const { line } = row
  const base = {
    fingerprint: line.fingerprint,
    date: line.date,
    amountCents: line.amountCents,
    label: line.label,
    merchantKey: line.merchantKey,
    categoryId: null,
    newCategoryName: null,
    matchId: null,
    proposedCategoryId: line.categoryId,
    confidence: line.confidence,
  }
  if (row.question && row.answer) {
    return row.question.kind === 'PAID'
      ? { ...base, decision: 'MATCH', matchId: row.question.match.id }
      : { ...base, decision: 'LINK_RECURRING' }
  }
  if (row.selected) {
    const named = row.categoryId === null
    return {
      ...base,
      decision: 'IMPORT',
      categoryId: row.categoryId,
      newCategoryName: named ? (row.newCategoryName ?? FALLBACK_CATEGORY) : null,
    }
  }
  if (line.decision === 'MATCH' && line.match) {
    return { ...base, decision: 'MATCH', matchId: line.match.id }
  }
  return { ...base, decision: 'IGNORE' }
}

/** Échéances à confirmer avant l'import (réponse « oui » à une échéance ouverte), avec le montant du relevé. */
export function occurrencesToConfirm(rows: Row[]): { occurrence: ForecastItem; amountCents: number }[] {
  return rows.flatMap((r) =>
    r.question?.kind === 'OPEN' && r.answer ? [{ occurrence: r.question.occurrence, amountCents: r.line.amountCents }] : [],
  )
}

/** Mois « 2026-11 » de chaque ligne, du plus récent au plus ancien. */
export function months(rows: Row[]): string[] {
  return [...new Set(rows.map((r) => r.line.date.slice(0, 7)))].sort().reverse()
}

/** Motif lisible d'une ligne ignorée d'office. */
export function reasonText(reason: string | null): string | null {
  switch (reason) {
    case 'INTERNAL_TRANSFER':
      return 'Virement entre vos comptes'
    case 'SAVING':
      return 'Épargne'
    case 'WITHDRAWAL':
      return "Retrait d'espèces"
    default:
      return null
  }
}
