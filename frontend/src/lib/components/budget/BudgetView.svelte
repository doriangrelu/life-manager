<script lang="ts">
  import { ms, rise } from '../../motion'
  import { CalendarCheck, ChevronLeft, ChevronRight, FileUp, Tags } from '@lucide/svelte'
  import { scale } from 'svelte/transition'
  import { onMount } from 'svelte'
  import { forecast as loadForecast } from '../../api/billsApi'
  import {
    deleteExpense,
    deleteIncome,
    listCategories,
    listUnclassified,
    monthlyBudget,
    setCategoryPlan,
  } from '../../api/budgetApi'
  import { getHousehold } from '../../api/householdApi'
  import { listProjects } from '../../api/projectApi'
  import type {
    Category,
    CategoryPlanInput,
    Expense,
    FlowDirection,
    ForecastItem,
    Income,
    Member,
    MonthlyBudget,
    Project,
    UnclassifiedGroup,
    UserProfile,
  } from '../../api/types'
  import { displayName } from '../../text'
  import { incomeTracking } from '../../householdSettings'
  import { memberName as nameOf, receiverName as receiverOf } from '../../members'
  import { formatCents } from '../../money'
  import { currentMonth, monthLabel, shiftMonth } from '../../month'
  import { categoryProgress, restToLive, type CategoryProgress } from '../../plan'
  import { periodDays } from '../../report'
  import { navigate, route } from '../../route'
  import ConfirmDialog from '../../ui/molecules/ConfirmDialog.svelte'
  import Fab from '../../ui/molecules/Fab.svelte'
  import Modal from '../../ui/molecules/Modal.svelte'
  import Segmented from '../../ui/molecules/Segmented.svelte'
  import Skeleton from '../../ui/atoms/Skeleton.svelte'
  import CategoryBreakdown from './CategoryBreakdown.svelte'
  import CategoryManager from './CategoryManager.svelte'
  import ExpenseForm from './ExpenseForm.svelte'
  import IncomeForm from './IncomeForm.svelte'
  import OperationList from './OperationList.svelte'
  import IncomeTrackingPromo from '../IncomeTrackingPromo.svelte'
  import MonthHero from './MonthHero.svelte'
  import PlanDialog from './PlanDialog.svelte'
  import StatementImport from './StatementImport.svelte'
  import UnclassifiedView from './UnclassifiedView.svelte'

  // Onglet Budget : la vue du mois, d'où l'on saisit, corrige ou supprime des dépenses.
  let { householdId, profile }: { householdId: string; profile: UserProfile } = $props()

  // Le mois vient de l'adresse ; mois courant par défaut.
  // Mois en cours, relu au retour sur l'application : laissée ouverte le 31 au soir, elle passe au mois suivant.
  let thisMonth = $state(currentMonth())
  onMount(() => {
    const onVisible = () => {
      if (document.visibilityState === 'visible') {
        thisMonth = currentMonth()
      }
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => document.removeEventListener('visibilitychange', onVisible)
  })
  const month = $derived($route.month ?? thisMonth)
  let budget = $state<MonthlyBudget | null>(null)
  // Dépenses et rentrées récurrentes encore attendues ce mois (aucune pour un mois passé).
  let upcoming = $state<ForecastItem[]>([])
  // Catégorie dont on règle le budget prévu.
  let planning = $state<CategoryProgress | null>(null)
  let planOpen = $state(false)
  let categories = $state<Category[]>([])
  let members = $state<Member[]>([])
  // Propriétaire : lui seul peut activer « Rentrées et bilan » depuis la carte de mise en avant.
  let ownerId = $state<string | null>(null)
  let error = $state<string | null>(null)
  // Mois en cours de chargement : l'ancien reste affiché, estompé.
  let loadingMonth = $state(false)

  let editorOpen = $state(false)
  let editing = $state<Expense | null>(null)
  let managingCategories = $state(false)
  // Fenêtre « Catégories » : catégories de dépenses ou de rentrées (choix proposé si le foyer suit ses rentrées).
  let managedKind = $state<FlowDirection>('EXPENSE')
  let deleting = $state<Expense | null>(null)
  let confirmingDelete = $state(false)
  // Suivi des rentrées : nouvelle saisie en dépense ou en rentrée, rentrée ouverte, rentrée à supprimer.
  let entryKind = $state<FlowDirection>('EXPENSE')
  let editingIncome = $state<Income | null>(null)
  let incomeCategories = $state<Category[]>([])
  let deletingIncome = $state<Income | null>(null)
  let confirmingIncomeDelete = $state(false)

  const modalTitle = $derived(
    editingIncome ? 'Modifier la rentrée' : editing ? 'Modifier la dépense' : $incomeTracking ? 'Nouvelle saisie' : 'Nouvelle dépense',
  )

  // Catégories de rentrées : chargées seulement si le foyer suit ses rentrées.
  $effect(() => {
    if ($incomeTracking) {
      run(async () => {
        incomeCategories = await listCategories(householdId, 'INCOME')
      })
    }
  })

  onMount(() =>
    run(async () => {
      const [household, loadedCategories, loadedProjects] = await Promise.all([
        getHousehold(householdId),
        listCategories(householdId),
        // Les projets ne servent qu'au rattachement : sans eux, le Budget reste utilisable.
        listProjects(householdId).catch(() => []),
      ])
      members = household.members
      ownerId = household.ownerId
      categories = loadedCategories
      projects = loadedProjects
    }),
  )

  // Projets du foyer : choix « Projet » de la saisie, et nom affiché sous chaque dépense rattachée.
  let projects = $state<Project[]>([])
  const projectName = (projectId: string | null) => {
    const project = projectId ? projects.find((p) => p.id === projectId) : undefined
    return project ? displayName(project.name) : null
  }

  // Chaque changement de mois (flèches, Précédent / Suivant) recharge le budget.
  $effect(() => {
    const shown = month
    run(() => loadMonth(shown))
  })

  async function loadMonth(shown: string = month) {
    loadingMonth = true
    try {
      const days = periodDays({ from: shown, to: shown })
      const [loaded, expected] = await Promise.all([
        monthlyBudget(householdId, shown),
        shown >= thisMonth ? upcomingOf(days) : Promise.resolve([]),
      ])
      // Réponse d'un mois quitté entre-temps : ignorée.
      if (shown === month) {
        budget = loaded
        upcoming = expected
      }
    } finally {
      if (shown === month) {
        loadingMonth = false
      }
    }
  }

  // Les échéances à venir ne servent qu'au prévu : sans elles (erreur des récurrents), le Budget reste affiché.
  async function upcomingOf(days: { from: string; to: string }): Promise<ForecastItem[]> {
    try {
      return await loadForecast(householdId, days.from, days.to)
    } catch {
      return []
    }
  }

  const progress = $derived(budget ? categoryProgress(budget, categories, upcoming) : [])
  // Reste à vivre : seulement si le foyer suit ses rentrées.
  const rest = $derived(
    budget && $incomeTracking
      ? restToLive({ incomeCents: budget.incomeCents, expenseCents: budget.totalCents, recurringExpenseCents: budget.recurringExpenseCents }, upcoming)
      : null,
  )

  function openPlan(line: CategoryProgress) {
    planning = line
    planOpen = true
  }

  // Un refus remonte à la fenêtre du budget prévu, qui l'affiche ; une fois enregistré, la fenêtre se ferme.
  async function savePlan(categoryId: string, plan: CategoryPlanInput): Promise<boolean> {
    await setCategoryPlan(householdId, categoryId, plan)
    error = null
    try {
      await loadMonth()
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    }
    return true
  }

  // Import de relevé : fenêtre plein écran, puis confirmation discrète sous la liste.
  let importing = $state(false)
  let importNotice = $state<string | null>(null)

  // Opérations importées restées en « Autre », par commerçant : lien « N opérations à classer ».
  let unclassified = $state<UnclassifiedGroup[]>([])
  let classifying = $state(false)
  const toClassify = $derived(unclassified.reduce((sum, g) => sum + g.count, 0))
  // Sans cette liste (erreur), le Budget reste utilisable : le lien n'apparaît simplement pas.
  async function loadUnclassified() {
    unclassified = await listUnclassified(householdId).catch(() => [])
  }
  onMount(() => {
    loadUnclassified()
  })

  // Après une saisie : le mois, et les catégories (une précision sous « Autre » a pu en créer une).
  async function reloadAfterSave() {
    const [loadedCategories, loadedIncomeCategories] = await Promise.all([
      listCategories(householdId),
      $incomeTracking ? listCategories(householdId, 'INCOME') : Promise.resolve(incomeCategories),
      loadMonth(),
      loadUnclassified(),
    ])
    categories = loadedCategories
    incomeCategories = loadedIncomeCategories
  }

  function changeMonth(delta: number) {
    const next = shiftMonth(month, delta)
    navigate({ section: 'budget', month: next === thisMonth ? undefined : next })
  }

  function openEditor(expense: Expense | null) {
    editing = expense
    editingIncome = null
    entryKind = 'EXPENSE'
    editorOpen = true
  }

  function openIncome(income: Income) {
    editing = null
    editingIncome = income
    entryKind = 'INCOME'
    editorOpen = true
  }

  function askDeleteIncome(income: Income) {
    deletingIncome = income
    confirmingIncomeDelete = true
  }

  function removeIncome() {
    const income = deletingIncome
    if (income) {
      editorOpen = false
      run(async () => {
        await deleteIncome(householdId, income.id)
        await loadMonth()
      })
    }
  }

  function askDelete(expense: Expense) {
    deleting = expense
    confirmingDelete = true
  }

  function remove() {
    const expense = deleting
    if (expense) {
      editorOpen = false
      run(async () => {
        await deleteExpense(householdId, expense.id)
        await loadMonth()
      })
    }
  }

  // Exécute une action et affiche son erreur éventuelle.
  async function run(action: () => Promise<void>) {
    error = null
    try {
      await action()
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    }
  }

  /** Nom d'un membre ; null désigne le foyer entier (« Commun »). */
  const memberName = (memberId: string | null) => nameOf(members, memberId)
  /** Qui reçoit une rentrée ; null = le foyer entier. */
  const receiverName = (memberId: string | null) => receiverOf(members, memberId)
</script>

<div class="month-nav">
  <button class="ghost icon" aria-label="Mois précédent" onclick={() => changeMonth(-1)}>
    <ChevronLeft size={20} strokeWidth={2.4} />
  </button>
  <div class="month-title">
    <h1>{monthLabel(month)}</h1>
    {#if month !== thisMonth}
      <button class="today soft" transition:scale={{ duration: ms(150), start: 0.8 }} onclick={() => navigate({ section: 'budget' })}>
        <CalendarCheck size={15} strokeWidth={2.4} /> Aujourd'hui
      </button>
    {/if}
  </div>
  <button class="ghost icon" aria-label="Mois suivant" onclick={() => changeMonth(1)}>
    <ChevronRight size={20} strokeWidth={2.4} />
  </button>
</div>

{#if error}
  <p class="error" role="alert">{error}</p>
{/if}

{#if budget}
  <div class="stack" class:reloading={loadingMonth} aria-busy={loadingMonth} in:rise>
    <MonthHero {budget} {memberName} incomeTracking={$incomeTracking === true} {rest} />
    {#if ownerId}
      <IncomeTrackingPromo {householdId} isOwner={ownerId === profile.userId} />
    {/if}
    {#if progress.length > 0}
      <CategoryBreakdown {budget} {progress} {memberName} onmanage={() => (managingCategories = true)} onplan={openPlan} />
    {/if}
    {#if toClassify > 0}
      <button class="soft to-classify" transition:scale={{ duration: ms(150), start: 0.9 }} onclick={() => (classifying = true)}>
        <Tags size={16} strokeWidth={2.4} />
        {toClassify} opération{toClassify > 1 ? 's' : ''} à classer
      </button>
    {/if}
    <OperationList
      withIncomes={$incomeTracking === true}
      expenses={budget.expenses}
      incomes={$incomeTracking ? budget.incomes : []}
      {categories}
      {incomeCategories}
      {memberName}
      {receiverName}
      {projectName}
      onopenexpense={openEditor}
      onopenincome={openIncome}
    />
    {#if progress.length === 0}
      <button class="link manage" onclick={() => (managingCategories = true)}>Gérer les catégories</button>
    {/if}
    {#if importNotice}
      <p class="notice" role="status">{importNotice}</p>
    {/if}
    <button class="soft import" onclick={() => (importing = true)}>
      <FileUp size={16} strokeWidth={2.4} /> Importer un relevé bancaire
    </button>
  </div>
{:else if !error}
  <Skeleton variant="hero" />
  <Skeleton variant="rows" count={5} />
{/if}

<Fab label={$incomeTracking ? 'Ajouter une dépense ou une rentrée' : 'Ajouter une dépense'} onclick={() => openEditor(null)} />

{#if importing}
  <StatementImport
    {householdId}
    {members}
    currentUserId={profile.userId}
    {categories}
    {incomeCategories}
    incomeTracking={$incomeTracking === true}
    ondone={(created) => {
      importNotice = created > 0 ? `${created} opération${created > 1 ? 's' : ''} importée${created > 1 ? 's' : ''}` : 'Relevé validé'
      run(reloadAfterSave)
    }}
    onclose={() => (importing = false)}
  />
{/if}

{#if classifying}
  <UnclassifiedView
    {householdId}
    groups={unclassified}
    {categories}
    ondone={() => run(reloadAfterSave)}
    onclose={() => (classifying = false)}
  />
{/if}

<Modal bind:open={editorOpen} title={modalTitle}>
  {#if $incomeTracking && !editing && !editingIncome}
    <div class="entry-kind">
      <Segmented
        label="Type de saisie"
        hideLabel
        options={[
          { value: 'EXPENSE', label: 'Dépense' },
          { value: 'INCOME', label: 'Rentrée' },
        ]}
        bind:value={entryKind}
      />
    </div>
  {/if}
  {#if entryKind === 'INCOME'}
    <IncomeForm
      {householdId}
      categories={incomeCategories}
      {members}
      currentUserId={profile.userId}
      income={editingIncome}
      onsaved={() => run(reloadAfterSave)}
      onclose={() => (editorOpen = false)}
      ondelete={askDeleteIncome}
    />
  {:else}
  <ExpenseForm
    {householdId}
    {categories}
    {members}
    {projects}
    currentUserId={profile.userId}
    expense={editing}
    onsaved={() => run(reloadAfterSave)}
    onclose={() => (editorOpen = false)}
    ondelete={askDelete}
  />
  {/if}
</Modal>

<ConfirmDialog
  bind:open={confirmingIncomeDelete}
  title="Supprimer la rentrée ?"
  message={deletingIncome ? `La rentrée de ${formatCents(deletingIncome.amountCents)} sera définitivement supprimée.` : ''}
  onconfirm={removeIncome}
/>

<PlanDialog bind:open={planOpen} line={planning} {month} onsave={savePlan} />

<Modal bind:open={managingCategories} title="Catégories">
  {#if $incomeTracking}
    <div class="entry-kind">
      <Segmented
        label="Catégories à gérer"
        hideLabel
        options={[
          { value: 'EXPENSE', label: 'Dépenses' },
          { value: 'INCOME', label: 'Rentrées' },
        ]}
        bind:value={managedKind}
      />
    </div>
  {/if}
  {#if $incomeTracking && managedKind === 'INCOME'}
    <CategoryManager {householdId} kind="INCOME" bind:categories={incomeCategories} />
  {:else}
    <CategoryManager {householdId} bind:categories />
  {/if}
</Modal>

<ConfirmDialog
  bind:open={confirmingDelete}
  title="Supprimer la dépense ?"
  message={deleting ? `La dépense de ${formatCents(deleting.amountCents)} sera définitivement supprimée.` : ''}
  onconfirm={remove}
/>

<style>
  .month-nav {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }
  .month-nav h1 {
    font-size: 1.1rem;
    text-transform: capitalize;
  }
  /* Titre du mois, et dessous le retour au mois en cours quand on consulte un autre mois. */
  .month-title {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
  }
  .today {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 32px;
    padding: 0 12px;
    border-radius: 999px;
    font-size: 0.8rem;
    font-weight: 800;
  }
  .manage {
    justify-self: center;
  }
  .import {
    justify-self: center;
    display: inline-flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 72px; /* reste visible au-dessus du bouton + flottant */
  }
  .to-classify {
    justify-self: start;
    display: inline-flex;
    align-items: center;
    gap: 8px;
    min-height: 40px;
    padding: 0 14px;
    border-radius: 999px;
    font-weight: 800;
  }
  .notice {
    margin: 0;
    text-align: center;
    font-weight: 700;
    color: var(--color-success);
  }
  .entry-kind {
    margin-bottom: 16px;
  }
</style>
