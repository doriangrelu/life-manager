<script lang="ts">
  import { Check, CircleCheckBig, Repeat, SkipForward, Undo2, X } from '@lucide/svelte'
  import { untrack } from 'svelte'
  import { fly } from 'svelte/transition'
  import { classifyMerchant, classifyMerchantInto, listCategories, undoClassification } from '../../api/budgetApi'
  import type { Category, ClassificationGroup, LearnedRule } from '../../api/types'
  import { confidenceLabel, guessReason } from '../../classification'
  import { quickChoices, runOrder, skipFirst, undoStepFor, type UndoStep } from '../../classificationRun'
  import { formatCents } from '../../money'
  import { ms } from '../../motion'
  import { navigate } from '../../route'
  import { displayName } from '../../text'
  import { formatDay } from '../../vehicles'
  import ProgressBar from '../../ui/atoms/ProgressBar.svelte'
  import TextDialog from '../../ui/molecules/TextDialog.svelte'

  // Classement à la chaîne : un commerçant à la fois, en plein écran. La proposition en gros bouton, quelques
  // autres catégories en un toucher, « Passer » renvoie le commerçant en fin de file, « Annuler » défait le dernier
  // choix (catégories, marque « à vérifier » et règle d'avant).
  let {
    householdId,
    groups,
    rules,
    categories,
    onclose,
  }: {
    householdId: string
    groups: ClassificationGroup[]
    rules: LearnedRule[]
    categories: Category[]
    /** changed : au moins un commerçant a été classé (la vue doit être relue). */
    onclose: (changed: boolean) => void
  } = $props()

  const NEW = '__new'

  let dialog: HTMLDialogElement | undefined = $state()
  // Copies de travail : la file avance, les règles et catégories suivent les choix.
  let queue = $state<ClassificationGroup[]>(untrack(() => runOrder(groups)))
  let knownRules = $state<LearnedRule[]>(untrack(() => [...rules]))
  let allCategories = $state<Category[]>(untrack(() => [...categories]))
  let history = $state<UndoStep[]>([])
  let done = $state(0)
  let changed = $state(false)
  let busy = $state(false)
  let error = $state<string | null>(null)
  let creating = $state(false)

  $effect(() => {
    if (dialog && !dialog.open) {
      dialog.showModal()
    }
  })

  const current = $derived(queue[0] ?? null)
  const total = $derived(done + queue.length)
  const isOther = (c: Category) => c.name.toLocaleLowerCase('fr') === 'autre'
  const choices = $derived(allCategories.filter((c) => !c.archived && !isOther(c)))
  const otherId = $derived(allCategories.find(isOther)?.id ?? null)
  const activeIds = $derived(new Set(choices.map((c) => c.id)))
  const proposed = $derived(
    current && current.guess.categoryId && current.guess.categoryId !== otherId ? current.guess.categoryId : null,
  )
  const quick = $derived(current ? quickChoices(current, activeIds, proposed) : [])
  const level = $derived(current ? (current.toReview ? 'À vérifier' : confidenceLabel(current.guess.confidence)) : null)
  const name = $derived(current ? displayName(current.label ?? current.key) : '')
  const familyHint = $derived(
    current?.family && !choices.some((c) => c.name.toLocaleLowerCase('fr') === current.family?.toLocaleLowerCase('fr'))
      ? current.family
      : null,
  )

  function categoryName(id: string | null): string {
    const found = allCategories.find((c) => c.id === id)
    return found ? displayName(found.name) : 'Catégorie supprimée'
  }

  function reason(group: ClassificationGroup): string | null {
    if (group.toReview && proposed) {
      return `Classée en ${categoryName(proposed)} à l'import : est-ce juste ?`
    }
    if (group.monthly && !group.guess.word && proposed) {
      return 'Revient chaque mois : un abonnement ?'
    }
    return proposed ? guessReason(group.guess, categoryName(proposed)) : null
  }

  function setRule(key: string, categoryId: string | null) {
    const others = knownRules.filter((rule) => rule.key !== key)
    knownRules = categoryId ? [...others, { key, categoryId }] : others
  }

  // Un choix : appel au serveur, puis le commerçant quitte la file (il revient avec « Annuler »).
  async function act(categoryId: string | null, request: () => Promise<unknown>) {
    const group = current
    if (!group || busy) {
      return
    }
    busy = true
    error = null
    try {
      const step = undoStepFor(group, knownRules)
      await request()
      history = [...history, step]
      setRule(group.key, categoryId ?? otherId)
      queue = queue.slice(1)
      done += 1
      changed = true
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    } finally {
      busy = false
    }
  }

  const classify = (categoryId: string | null) =>
    act(categoryId, () => classifyMerchant(householdId, current!.key, categoryId))

  async function create(categoryName: string) {
    const key = current!.key
    await act(null, () => classifyMerchantInto(householdId, key, categoryName))
    // La nouvelle catégorie rejoint la liste ; la règle du commerçant pointe vers elle.
    allCategories = await listCategories(householdId)
    const created = allCategories.find((c) => c.name.toLocaleLowerCase('fr') === categoryName.trim().toLocaleLowerCase('fr'))
    setRule(key, created?.id ?? null)
  }

  async function undo() {
    const step = history.at(-1)
    if (!step || busy) {
      return
    }
    busy = true
    error = null
    try {
      await undoClassification(householdId, step.group.key, {
        expenseIds: step.expenseIds,
        categoryId: step.categoryId,
        toReview: step.toReview,
        previousRule: step.previousRule,
      })
      history = history.slice(0, -1)
      setRule(step.group.key, step.previousRule)
      queue = [step.group, ...queue]
      done -= 1
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    } finally {
      busy = false
    }
  }

  function close() {
    dialog?.close()
  }

  function toRecurring() {
    close()
    navigate({ section: 'charges' })
  }
</script>

<dialog bind:this={dialog} class="full" aria-labelledby="run-title" onclose={() => onclose(changed)}>
  <header>
    <div class="title">
      <h2 id="run-title">Classement à la chaîne</h2>
      <span class="muted small" aria-live="polite">{Math.min(done + 1, total)} / {total}</span>
    </div>
    <button class="icon ghost" aria-label="Fermer" onclick={close}><X size={18} strokeWidth={2.4} /></button>
  </header>
  <div class="progress"><ProgressBar ratio={total === 0 ? 1 : done / total} color="var(--color-primary)" /></div>

  <div class="content">
    {#if current}
      {#key current.key}
        <section class="card" aria-busy={busy} in:fly={{ x: 40, duration: ms(180) }}>
          <div class="who">
            <strong class="name">{name}</strong>
            <span class="muted small">
              {current.count} opération{current.count > 1 ? 's' : ''} · dernière le {formatDay(current.lastDay)}
            </span>
            <span class="amount">−{formatCents(current.totalCents)}</span>
            {#if current.monthly}
              <span class="monthly"><Repeat size={14} strokeWidth={2.4} /> Revient chaque mois</span>
            {/if}
          </div>

          {#if proposed && level}
            <p class="proposal">
              <span class="level" class:check={current.toReview || current.guess.confidence === 'CHECK'}>{level}</span>
              {#if reason(current)}<span class="muted small">{reason(current)}</span>{/if}
            </p>
            <button class="accept" disabled={busy} onclick={() => classify(proposed)}>
              <Check size={20} strokeWidth={2.6} />
              <span>{current.toReview ? 'Confirmer' : 'Ranger en'} {categoryName(proposed)}</span>
            </button>
          {:else}
            <p class="muted small">Pas d'idée pour ce commerçant : choisissez sa catégorie.</p>
          {/if}

          {#if quick.length > 0}
            <div class="quick" role="group" aria-label="Autres catégories">
              {#each quick as id (id)}
                <button class="soft" disabled={busy} onclick={() => classify(id)}>{categoryName(id)}</button>
              {/each}
            </div>
          {/if}

          <select
            aria-label="Autre catégorie pour {name}"
            disabled={busy}
            onchange={(e) => {
              const select = e.currentTarget as HTMLSelectElement
              const value = select.value
              select.value = ''
              if (value === NEW) {
                creating = true
              } else if (value) {
                classify(value)
              }
            }}
          >
            <option value="">Autre catégorie…</option>
            <option value={NEW}>+ Nouvelle catégorie{familyHint ? ` (${familyHint})` : ''}…</option>
            {#each choices.filter((c) => c.id !== proposed && !quick.includes(c.id)) as category (category.id)}
              <option value={category.id}>{displayName(category.name)}</option>
            {/each}
          </select>

          <div class="secondary">
            {#if !current.toReview}
              <button class="ghost" disabled={busy} onclick={() => classify(null)}>Laisser en Autre</button>
            {/if}
            <button class="ghost" disabled={busy || queue.length < 2} onclick={() => (queue = skipFirst(queue))}>
              <SkipForward size={16} /> Passer
            </button>
          </div>
          {#if current.monthly}
            <button class="link" onclick={toRecurring}>En faire une dépense récurrente</button>
          {/if}
        </section>
      {/key}
    {:else}
      <section class="card end" in:fly={{ y: 20, duration: ms(200) }}>
        <span class="bubble" aria-hidden="true"><CircleCheckBig size={28} /></span>
        <strong>Tout est classé</strong>
        <span class="muted">
          {done} commerçant{done > 1 ? 's' : ''} classé{done > 1 ? 's' : ''}. Les prochains imports s'en souviendront.
        </span>
        <button class="large" onclick={close}>Terminer</button>
      </section>
    {/if}
    {#if error}
      <p class="error" role="alert">{error}</p>
    {/if}
  </div>

  <footer>
    <button class="soft undo" disabled={busy || history.length === 0} onclick={undo}>
      <Undo2 size={16} />
      {history.length > 0 ? `Annuler : ${displayName(history.at(-1)!.group.label ?? history.at(-1)!.group.key)}` : 'Annuler'}
    </button>
  </footer>
</dialog>

<TextDialog
  bind:open={creating}
  title="Nouvelle catégorie"
  label="Nom de la catégorie pour {name}"
  initial={familyHint ?? ''}
  maxlength={40}
  submitLabel="Créer et ranger"
  onsubmit={create}
/>

<style>
  /* Plein écran, contenu centré et limité en largeur sur grand écran. */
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
  footer,
  .progress {
    flex-shrink: 0;
    background: var(--color-surface);
  }
  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: calc(10px + env(safe-area-inset-top)) 16px 8px;
  }
  .title {
    display: flex;
    align-items: baseline;
    gap: 10px;
    min-width: 0;
  }
  .title h2 {
    font-size: 1.2rem;
  }
  .progress {
    padding: 0 16px 10px;
    border-bottom: 1px solid var(--color-border);
  }
  footer {
    padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
    border-top: 1px solid var(--color-border);
  }
  .content {
    flex: 1;
    overflow-x: hidden;
    overflow-y: auto;
    overscroll-behavior: contain;
    padding: 16px;
    display: grid;
    align-content: start;
    gap: 12px;
  }
  .card,
  .undo {
    width: 100%;
    max-width: 520px;
    justify-self: center;
  }
  .undo {
    display: flex;
    margin: 0 auto;
    justify-content: center;
    gap: 8px;
    min-height: 44px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .card {
    display: grid;
    gap: 14px;
    padding: 18px 16px;
    border-radius: var(--radius-lg);
    background: var(--color-surface);
  }
  .card[aria-busy='true'] {
    opacity: 0.7;
  }
  .who {
    display: grid;
    gap: 4px;
    justify-items: start;
  }
  .name {
    font-size: 1.35rem;
    font-weight: 800;
    overflow-wrap: anywhere;
  }
  .amount {
    font-size: 1.1rem;
    font-weight: 800;
    font-variant-numeric: tabular-nums;
    color: var(--color-danger);
  }
  .monthly {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 2px 10px;
    border-radius: 999px;
    background: var(--color-primary-soft);
    color: var(--color-on-primary-soft);
    font-size: 0.8rem;
    font-weight: 700;
  }
  .small {
    font-size: 0.85rem;
  }
  .proposal {
    margin: 0;
    display: flex;
    align-items: baseline;
    flex-wrap: wrap;
    gap: 6px 8px;
  }
  .level {
    flex: none;
    padding: 2px 8px;
    border-radius: 999px;
    background: var(--color-primary-soft);
    color: var(--color-on-primary-soft);
    font-size: 0.75rem;
    font-weight: 800;
  }
  .level.check {
    background: var(--color-warning-soft);
    color: color-mix(in srgb, var(--color-warning) 65%, var(--color-text));
  }
  .accept {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    min-height: 56px;
    padding: 0 16px;
    border-radius: var(--radius-lg);
    background: var(--color-primary);
    color: var(--color-on-primary);
    font-size: 1.05rem;
    font-weight: 800;
  }
  .accept span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .quick {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
  }
  .quick button {
    min-height: 44px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .secondary {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(0, 1fr));
    gap: 8px;
  }
  .secondary button {
    min-height: 44px;
    padding: 0 10px;
    white-space: nowrap;
    font-size: 0.9rem;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
  }
  .link {
    justify-self: start;
  }
  .end {
    justify-items: center;
    text-align: center;
    padding: 32px 16px;
  }
  .end .large {
    width: 100%;
  }
  .bubble {
    display: grid;
    place-items: center;
    width: 56px;
    height: 56px;
    border-radius: 50%;
    background: var(--color-primary-soft);
    color: var(--color-on-primary-soft);
  }
</style>
