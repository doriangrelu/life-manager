<script lang="ts">
  import { FileUp, X } from '@lucide/svelte'
  import { untrack } from 'svelte'
  import { importStatement, previewStatement } from '../../api/budgetApi'
  import { confirmOccurrence, forecast } from '../../api/billsApi'
  import type { Category, Member } from '../../api/types'
  import { payerOptions } from '../../members'
  import { formatCents } from '../../money'
  import { monthLabel } from '../../month'
  import {
    filterOf,
    initialRows,
    months,
    occurrencesToConfirm,
    openIncomeOccurrences,
    pendingQuestions,
    reasonText,
    toImportLine,
    type Filter,
    type Row,
  } from '../../statementImport'
  import { displayName } from '../../text'
  import { formatDay } from '../../vehicles'
  import Segmented from '../../ui/molecules/Segmented.svelte'

  // Import d'un relevé (OFX ou CSV de la banque) en plein écran : fichier et titulaire, puis validation ligne
  // par ligne. Rien n'entre dans le budget avant « Importer ».
  let {
    householdId,
    members,
    currentUserId,
    categories,
    incomeCategories,
    incomeTracking,
    ondone,
    onclose,
  }: {
    householdId: string
    members: Member[]
    currentUserId: string
    categories: Category[]
    incomeCategories: Category[]
    incomeTracking: boolean
    ondone: (created: number) => void
    onclose: () => void
  } = $props()

  let dialog: HTMLDialogElement | undefined = $state()
  let payerId = $state(untrack(() => currentUserId)) // titulaire par défaut : le membre connecté
  let file = $state<File | null>(null)
  let rows = $state<Row[]>([])
  let alreadyImported = $state(0)
  let step = $state<'pick' | 'review'>('pick')
  let filter = $state<Filter>('todo')
  let busy = $state(false)
  let error = $state<string | null>(null)

  const visible = $derived(rows.filter((r) => !r.hidden))
  const counts = $derived({
    todo: visible.filter((r) => filterOf(r) === 'todo').length,
    matched: visible.filter((r) => filterOf(r) === 'matched').length,
    ignored: visible.filter((r) => filterOf(r) === 'ignored').length,
  })
  const shown = $derived(visible.filter((r) => filterOf(r) === filter))
  const pending = $derived(pendingQuestions(rows))
  const toCreate = $derived(visible.filter((r) => (r.question ? r.answer === false && r.selected : r.selected)).length)
  const activeExpense = $derived(categories.filter((c) => !c.archived))
  const activeIncome = $derived(incomeCategories.filter((c) => !c.archived))

  $effect(() => {
    if (dialog && !dialog.open) {
      dialog.showModal()
    }
  })

  async function read() {
    if (!file) {
      return
    }
    busy = true
    error = null
    try {
      const holder = members.find((m) => m.memberId === payerId)?.displayName ?? ''
      const preview = await previewStatement(householdId, file, holder)
      const dates = preview.lines.map((l) => l.date).sort()
      const open = dates.length > 0 && incomeTracking ? await openIncomes(dates[0], dates[dates.length - 1]) : []
      rows = initialRows(preview.lines, open, incomeTracking)
      alreadyImported = preview.alreadyImported
      filter = 'todo'
      step = 'review'
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    } finally {
      busy = false
    }
  }

  // Échéances de rentrées récurrentes ouvertes autour des dates du relevé (7 jours de marge).
  async function openIncomes(from: string, to: string) {
    const shift = (day: string, days: number) =>
      new Date(Date.parse(`${day}T00:00:00Z`) + days * 86_400_000).toISOString().slice(0, 10)
    return openIncomeOccurrences(await forecast(householdId, shift(from, -7), shift(to, 7)))
  }

  async function submit() {
    busy = true
    error = null
    try {
      // D'abord les échéances récurrentes associées : leur rentrée arrive avec le montant réel du relevé.
      for (const { occurrence, amountCents } of occurrencesToConfirm(rows)) {
        await confirmOccurrence(householdId, occurrence.chargeId, occurrence.occurrenceId ?? '', amountCents)
      }
      const lines = rows.map(toImportLine).filter((l) => l !== null)
      const result = await importStatement(householdId, payerId, lines)
      ondone(result.created)
      close()
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    } finally {
      busy = false
    }
  }

  function close() {
    dialog?.close()
  }

  function answer(row: Row, yes: boolean) {
    row.answer = yes
    row.selected = !yes
  }

  function categoryValue(row: Row): string {
    return row.categoryId ?? ''
  }

  function setCategory(row: Row, value: string) {
    row.categoryId = value || null
    row.newCategoryName = value ? null : row.newCategoryName
  }

  const questionText = (row: Row) =>
    row.question?.kind === 'PAID'
      ? `C'est la rentrée récurrente déjà notée (${formatCents(row.question.match.amountCents)} le ${formatDay(row.question.match.date)}) ?`
      : row.question?.kind === 'OPEN'
        ? `C'est « ${row.question.occurrence.name} » (prévu ${formatCents(row.question.occurrence.expectedCents)}) ?`
        : ''
</script>

<dialog bind:this={dialog} class="full" aria-labelledby="import-title" onclose={onclose}>
  <header>
    <h2 id="import-title">{step === 'pick' ? 'Importer un relevé' : 'Relevé à valider'}</h2>
    <button class="icon ghost" aria-label="Fermer" onclick={close}><X size={18} strokeWidth={2.4} /></button>
  </header>

  <div class="content">
    {#if step === 'pick'}
      <div class="stack">
        <p class="muted">
          Choisissez l'export <strong>OFX</strong> (recommandé) ou <strong>CSV</strong> de votre banque, sur la
          période de votre choix. Les opérations déjà importées sont reconnues : rien n'est compté deux fois.
        </p>
        <label class="file">
          <FileUp size={22} />
          <span>{file ? file.name : 'Choisir le fichier'}</span>
          <input
            type="file"
            accept=".ofx,.csv,text/csv,application/x-ofx"
            onchange={(e) => (file = (e.currentTarget as HTMLInputElement).files?.[0] ?? null)}
          />
        </label>
        {#if members.length > 1}
          <Segmented label="Compte de" options={payerOptions(members)} bind:value={payerId} />
        {/if}
        <p class="muted small">Le fichier n'est pas conservé : seules les opérations que vous validez sont gardées.</p>
      </div>
    {:else}
      <p class="summary muted">
        {counts.todo} à valider · {counts.matched} déjà dans le budget · {counts.ignored} ignorées{#if alreadyImported > 0}
          · {alreadyImported} déjà importées{/if}
      </p>
      <div class="filters" role="group" aria-label="Afficher">
        <button class="chip" class:on={filter === 'todo'} onclick={() => (filter = 'todo')}>À valider ({counts.todo})</button>
        <button class="chip" class:on={filter === 'matched'} onclick={() => (filter = 'matched')}>Déjà là ({counts.matched})</button>
        <button class="chip" class:on={filter === 'ignored'} onclick={() => (filter = 'ignored')}>Ignorées ({counts.ignored})</button>
      </div>
      {#if shown.length === 0}
        <p class="muted empty">Rien ici.</p>
      {/if}
      {#each months(shown) as month (month)}
        <h3 class="month">{monthLabel(month)}</h3>
        <ul class="lines">
          {#each shown.filter((r) => r.line.date.startsWith(month)) as row (row.line.fingerprint)}
            {@const credit = row.line.amountCents > 0}
            <li class="line" class:off={!row.selected && !row.question}>
              <div class="main">
                {#if !row.question}
                  <input
                    type="checkbox"
                    aria-label="Importer {row.line.label}"
                    checked={row.selected}
                    onchange={(e) => (row.selected = (e.currentTarget as HTMLInputElement).checked)}
                  />
                {/if}
                <div class="text">
                  <strong>{row.line.label}</strong>
                  <span class="muted small">
                    {formatDay(row.line.date)}{#if reasonText(row.line.reason)} · {reasonText(row.line.reason)}{/if}
                    {#if row.line.decision === 'MATCH' && row.line.match && !row.selected}
                      · déjà noté {row.line.match.label ? `« ${displayName(row.line.match.label)} »` : ''}
                    {/if}
                  </span>
                </div>
                <span class="amount" class:credit>{credit ? '+' : '−'}{formatCents(Math.abs(row.line.amountCents))}</span>
              </div>
              {#if row.question}
                <div class="question">
                  <p>{questionText(row)}</p>
                  <div class="answers">
                    <button class="soft" class:on={row.answer === true} onclick={() => answer(row, true)}>Oui, l'associer</button>
                    <button class="soft" class:on={row.answer === false} onclick={() => answer(row, false)}>Non, rentrée à part</button>
                  </div>
                </div>
              {/if}
              {#if row.selected}
                <select
                  aria-label="Catégorie de {row.line.label}"
                  value={categoryValue(row)}
                  onchange={(e) => setCategory(row, (e.currentTarget as HTMLSelectElement).value)}
                >
                  <option value="">{row.newCategoryName ?? 'À classer (Autre)'}</option>
                  {#each credit ? activeIncome : activeExpense as category (category.id)}
                    <option value={category.id}>{displayName(category.name)}</option>
                  {/each}
                </select>
              {/if}
            </li>
          {/each}
        </ul>
      {/each}
    {/if}
    {#if error}
      <p class="error" role="alert">{error}</p>
    {/if}
  </div>

  <footer>
    {#if step === 'pick'}
      <button class="large" disabled={!file || busy} aria-busy={busy} onclick={read}>Lire le relevé</button>
    {:else}
      <button class="large" disabled={busy || pending > 0} aria-busy={busy} onclick={submit}>
        {pending > 0
          ? `${pending} question${pending > 1 ? 's' : ''} à trancher`
          : toCreate > 0
            ? `Importer ${toCreate} opération${toCreate > 1 ? 's' : ''}`
            : 'Valider le relevé'}
      </button>
    {/if}
  </footer>
</dialog>

<style>
  /* Plein écran sur mobile, grande fenêtre centrée sur ordinateur. */
  .full {
    border: none;
    padding: 0;
    margin: 0;
    width: 100%;
    max-width: 100%;
    height: 100dvh;
    max-height: 100dvh;
    background: var(--color-bg);
    color: var(--color-text);
    overflow: hidden;
  }
  .full[open] {
    display: flex;
    flex-direction: column;
  }
  .full::backdrop {
    background: var(--color-backdrop);
  }
  :global(html:has(dialog.full[open])) {
    overflow: hidden;
  }
  header,
  footer {
    flex-shrink: 0;
    padding: calc(10px + env(safe-area-inset-top)) 16px 10px;
    background: var(--color-surface);
  }
  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    border-bottom: 1px solid var(--color-border);
  }
  header h2 {
    font-size: 1.2rem;
  }
  footer {
    padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
    border-top: 1px solid var(--color-border);
  }
  footer button {
    width: 100%;
  }
  .content {
    flex: 1;
    overflow-x: hidden;
    overflow-y: auto;
    overscroll-behavior: contain;
    padding: 16px;
    display: grid;
    align-content: start;
    /* Chaque bloc garde sa hauteur naturelle (sinon la rangée de filtres, qui défile, serait écrasée). */
    grid-auto-rows: max-content;
    gap: 12px;
  }
  .file {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 18px;
    border: 2px dashed var(--color-border);
    border-radius: var(--radius-lg);
    background: var(--color-surface);
    color: var(--color-text);
    font-size: 1rem;
    cursor: pointer;
  }
  .file input {
    position: absolute;
    width: 1px;
    height: 1px;
    opacity: 0;
  }
  .file:focus-within {
    border-color: var(--color-primary);
  }
  .small {
    font-size: 0.85rem;
  }
  .summary {
    margin: 0;
    font-size: 0.9rem;
  }
  .filters {
    display: flex;
    gap: 8px;
    overflow-x: auto;
  }
  .chip {
    flex-shrink: 0;
    min-height: 36px;
    padding: 0 14px;
    border-radius: 999px;
    background: var(--color-surface);
    color: var(--color-text);
    box-shadow: none;
    border: 1px solid var(--color-border);
    font-size: 0.85rem;
    font-weight: 700;
  }
  .chip.on {
    background: var(--color-primary);
    border-color: var(--color-primary);
    color: var(--color-on-primary);
  }
  .month {
    margin: 8px 0 0;
    font-size: 0.85rem;
    color: var(--color-text-muted);
    text-transform: capitalize;
  }
  .lines {
    list-style: none;
    margin: 0;
    padding: 0;
    display: grid;
    gap: 8px;
  }
  .line {
    display: grid;
    gap: 10px;
    padding: 12px;
    border-radius: var(--radius-lg);
    background: var(--color-surface);
  }
  .line.off .text,
  .line.off .amount {
    opacity: 0.6;
  }
  .main {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .main input[type='checkbox'] {
    flex-shrink: 0;
    accent-color: var(--color-primary);
  }
  .text {
    flex: 1;
    min-width: 0;
    display: grid;
    gap: 2px;
  }
  .text strong {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .amount {
    font-weight: 800;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
    color: var(--color-danger);
  }
  .amount.credit {
    color: var(--color-success);
  }
  .question {
    padding: 10px 12px;
    border-radius: var(--radius-md);
    background: var(--color-primary-soft);
    color: var(--color-on-primary-soft);
  }
  .question p {
    margin: 0 0 8px;
    font-weight: 700;
    font-size: 0.9rem;
  }
  .answers {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  .answers button {
    min-height: 36px;
    padding: 0 12px;
    font-size: 0.85rem;
  }
  .answers button.on {
    background: var(--color-primary);
    color: var(--color-on-primary);
  }
  .empty {
    text-align: center;
  }

  @media (min-width: 900px) {
    .full {
      margin: auto;
      width: min(720px, 92vw);
      height: 88dvh;
      border-radius: var(--radius-xl);
    }
    header {
      padding-top: 14px;
    }
  }
</style>
