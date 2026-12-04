import { apiForm, apiRequest } from './http'
import type {
  BudgetReport,
  Category,
  CategoryGuess,
  CategoryPlanInput,
  Classification,
  Expense,
  ExpenseInput,
  FlowDirection,
  Income,
  IncomeInput,
  MonthlyBudget,
  StatementImportLine,
  StatementPreview,
} from './types'

const base = (householdId: string) => `/households/${householdId}`

// Catégories de dépenses ou de rentrées : mêmes actions, adresses différentes.
const categoriesOf = (householdId: string, kind: FlowDirection) =>
  `${base(householdId)}/${kind === 'INCOME' ? 'income' : 'expense'}-categories`

/** Catégories de dépenses (par défaut) ou de rentrées (suggestions créées au premier affichage). */
export function listCategories(householdId: string, kind: FlowDirection = 'EXPENSE'): Promise<Category[]> {
  return apiRequest('GET', categoriesOf(householdId, kind))
}

export function addCategory(householdId: string, name: string, kind: FlowDirection = 'EXPENSE'): Promise<Category> {
  return apiRequest('POST', categoriesOf(householdId, kind), { name })
}

export function renameCategory(
  householdId: string,
  categoryId: string,
  name: string,
  kind: FlowDirection = 'EXPENSE',
): Promise<Category> {
  return apiRequest('PUT', `${categoriesOf(householdId, kind)}/${categoryId}`, { name })
}

export function archiveCategory(householdId: string, categoryId: string, kind: FlowDirection = 'EXPENSE'): Promise<Category> {
  return apiRequest('POST', `${categoriesOf(householdId, kind)}/${categoryId}/archive`)
}

export function reactivateCategory(
  householdId: string,
  categoryId: string,
  kind: FlowDirection = 'EXPENSE',
): Promise<Category> {
  return apiRequest('POST', `${categoriesOf(householdId, kind)}/${categoryId}/reactivate`)
}

/** Fixe ou retire le budget prévu d'une catégorie de dépenses. */
export function setCategoryPlan(householdId: string, categoryId: string, plan: CategoryPlanInput): Promise<void> {
  return apiRequest('PUT', `${categoriesOf(householdId, 'EXPENSE')}/${categoryId}/budget`, plan)
}

export function recordExpense(householdId: string, expense: ExpenseInput): Promise<Expense> {
  return apiRequest('POST', `${base(householdId)}/expenses`, expense)
}

export function correctExpense(householdId: string, expenseId: string, expense: ExpenseInput): Promise<Expense> {
  return apiRequest('PUT', `${base(householdId)}/expenses/${expenseId}`, expense)
}

/** Lit un relevé OFX ou CSV et propose une décision par opération ; rien n'est enregistré. */
export function previewStatement(householdId: string, file: File, holderName: string): Promise<StatementPreview> {
  const form = new FormData()
  form.append('file', file, file.name)
  form.append('holderName', holderName)
  return apiForm(`/households/${householdId}/statements/preview`, form)
}

/** Applique les décisions ; renvoie le nombre de dépenses et rentrées créées. */
export function importStatement(
  householdId: string,
  payerId: string,
  lines: StatementImportLine[],
): Promise<{ created: number }> {
  return apiRequest('POST', `/households/${householdId}/statements/import`, { payerId, lines })
}

const classification = (householdId: string) => `${base(householdId)}/classification`

/** Classement : à classer (avec la proposition de l'appli), règles apprises, derniers imports, suggestions. */
export function getClassification(householdId: string): Promise<Classification> {
  return apiRequest('GET', classification(householdId))
}

/** Nombre de dépenses à classer (badge). */
export function countToClassify(householdId: string): Promise<{ count: number }> {
  return apiRequest('GET', `${classification(householdId)}/count`)
}

/** Catégorie proposée pour un libellé tapé à la main. */
export function guessCategory(householdId: string, label: string): Promise<CategoryGuess> {
  return apiRequest('GET', `${classification(householdId)}/guess?label=${encodeURIComponent(label)}`)
}

/** Classe toutes les dépenses à classer du commerçant (catégorie choisie) ou le laisse en « Autre » (null). */
export function classifyMerchant(
  householdId: string,
  key: string,
  categoryId: string | null,
): Promise<{ reclassified: number }> {
  const body = categoryId ? { categoryId } : { keep: true }
  return apiRequest('POST', `${classification(householdId)}/merchants/${encodeURIComponent(key)}`, body)
}

/** Crée la catégorie (ou réutilise celle de ce nom) et y range toutes les dépenses à classer du commerçant. */
export function classifyMerchantInto(
  householdId: string,
  key: string,
  newCategoryName: string,
): Promise<{ reclassified: number }> {
  return apiRequest('POST', `${classification(householdId)}/merchants/${encodeURIComponent(key)}`, { newCategoryName })
}

/** État d'avant un classement, pour l'annuler : catégorie et marque « à vérifier » des dépenses, règle d'avant. */
export interface UndoState {
  expenseIds: string[]
  categoryId: string
  toReview: boolean
  previousRule: string | null
}

/** Défait le dernier classement d'un commerçant (classement à la chaîne). */
export function undoClassification(householdId: string, key: string, state: UndoState): Promise<void> {
  return apiRequest('POST', `${classification(householdId)}/merchants/${encodeURIComponent(key)}/undo`, state)
}

/** Change la catégorie d'une règle apprise (imports suivants). */
export function changeRule(householdId: string, key: string, categoryId: string): Promise<void> {
  return apiRequest('PUT', `${classification(householdId)}/rules/${encodeURIComponent(key)}`, { categoryId })
}

/** Oublie une règle apprise. */
export function deleteRule(householdId: string, key: string): Promise<void> {
  return apiRequest('DELETE', `${classification(householdId)}/rules/${encodeURIComponent(key)}`)
}

/** Accepte une suggestion : crée (ou réutilise) la catégorie et y range les opérations de la famille. */
export function applySuggestion(
  householdId: string,
  family: string,
): Promise<{ categoryId: string; classified: number }> {
  return apiRequest('POST', `${classification(householdId)}/suggestions/${encodeURIComponent(family)}`)
}

export function deleteExpense(householdId: string, expenseId: string): Promise<void> {
  return apiRequest('DELETE', `${base(householdId)}/expenses/${expenseId}`)
}

export function recordIncome(householdId: string, income: IncomeInput): Promise<Income> {
  return apiRequest('POST', `${base(householdId)}/incomes`, income)
}

export function correctIncome(householdId: string, incomeId: string, income: IncomeInput): Promise<Income> {
  return apiRequest('PUT', `${base(householdId)}/incomes/${incomeId}`, income)
}

export function deleteIncome(householdId: string, incomeId: string): Promise<void> {
  return apiRequest('DELETE', `${base(householdId)}/incomes/${incomeId}`)
}

/** Vue d'un mois, ex. month = « 2026-11 ». */
export function monthlyBudget(householdId: string, month: string): Promise<MonthlyBudget> {
  return apiRequest('GET', `${base(householdId)}/budget/${month}`)
}

/** Bilan réalisé de from à to inclus (mois « 2026-10 »), 24 mois au plus. */
export function budgetReport(householdId: string, from: string, to: string): Promise<BudgetReport> {
  return apiRequest('GET', `${base(householdId)}/report?from=${from}&to=${to}`)
}
