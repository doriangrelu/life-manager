<script lang="ts">
  import { X } from '@lucide/svelte'
  import { flip } from 'svelte/animate'
  import { fade } from 'svelte/transition'
  import { classifyMerchant } from '../../api/budgetApi'
  import type { Category, UnclassifiedGroup } from '../../api/types'
  import { formatCents } from '../../money'
  import { listMove, ms } from '../../motion'
  import { displayName } from '../../text'
  import { formatDay } from '../../vehicles'

  // Opérations importées restées en « Autre », par commerçant : un choix de catégorie reclasse tout le groupe
  // et sert aux imports suivants ; « Laisser en Autre » le retire de la liste pour de bon.
  let {
    householdId,
    groups,
    categories,
    ondone,
    onclose,
  }: {
    householdId: string
    groups: UnclassifiedGroup[]
    categories: Category[]
    /** Au moins un commerçant classé : le mois est à recharger. */
    ondone: () => void
    onclose: () => void
  } = $props()

  let dialog: HTMLDialogElement | undefined = $state()
  let busyKey = $state<string | null>(null)
  let error = $state<string | null>(null)
  let changed = $state(false)
  // Commerçants déjà traités dans cette fenêtre : ils disparaissent de la liste.
  let done = $state<string[]>([])

  const left = $derived(groups.filter((g) => !done.includes(g.key)))
  const remaining = $derived(left.reduce((sum, g) => sum + g.count, 0))
  const choices = $derived(categories.filter((c) => !c.archived && c.name.toLocaleLowerCase('fr') !== 'autre'))

  $effect(() => {
    if (dialog && !dialog.open) {
      dialog.showModal()
    }
  })

  async function classify(group: UnclassifiedGroup, categoryId: string | null) {
    busyKey = group.key
    error = null
    try {
      await classifyMerchant(householdId, group.key, categoryId)
      done = [...done, group.key]
      changed = true
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    } finally {
      busyKey = null
    }
  }

  function closed() {
    if (changed) {
      ondone()
    }
    onclose()
  }

  const nameOf = (group: UnclassifiedGroup) => displayName(group.label ?? group.key)
</script>

<dialog bind:this={dialog} class="full" aria-labelledby="unclassified-title" onclose={closed}>
  <header>
    <h2 id="unclassified-title">À classer</h2>
    <button class="icon ghost" aria-label="Fermer" onclick={() => dialog?.close()}><X size={18} strokeWidth={2.4} /></button>
  </header>

  <div class="content">
    <p class="muted intro">
      {#if remaining > 0}
        {remaining} opération{remaining > 1 ? 's' : ''} importée{remaining > 1 ? 's' : ''} en « Autre ». Une catégorie
        choisie pour un commerçant classe toutes ses opérations et servira aux prochains imports.
      {:else}
        Tout est classé.
      {/if}
    </p>
    {#if error}
      <p class="error" role="alert">{error}</p>
    {/if}
    <ul class="groups">
      {#each left as group (group.key)}
        <li class="group" animate:flip={listMove} out:fade={{ duration: ms(150) }} aria-busy={busyKey === group.key}>
          <div class="main">
            <div class="text">
              <strong>{nameOf(group)}</strong>
              <span class="muted small">
                {group.count} opération{group.count > 1 ? 's' : ''} · dernière le {formatDay(group.lastDay)}
              </span>
            </div>
            <span class="amount">−{formatCents(group.totalCents)}</span>
          </div>
          <div class="actions">
            <select
              aria-label="Catégorie de {nameOf(group)}"
              disabled={busyKey !== null}
              onchange={(e) => {
                const value = (e.currentTarget as HTMLSelectElement).value
                if (value) classify(group, value)
              }}
            >
              <option value="">Choisir une catégorie…</option>
              {#each choices as category (category.id)}
                <option value={category.id}>{displayName(category.name)}</option>
              {/each}
            </select>
            <button class="soft keep" disabled={busyKey !== null} onclick={() => classify(group, null)}>
              Laisser en Autre
            </button>
          </div>
        </li>
      {/each}
    </ul>
  </div>

  <footer>
    <button class="large" onclick={() => dialog?.close()}>Terminé</button>
  </footer>
</dialog>

<style>
  /* Plein écran sur mobile, grande fenêtre centrée sur ordinateur (comme l'import de relevé). */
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
    background: var(--color-surface);
  }
  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: calc(10px + env(safe-area-inset-top)) 16px 10px;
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
    grid-auto-rows: max-content;
    gap: 12px;
  }
  .intro {
    margin: 0;
    font-size: 0.9rem;
  }
  .groups {
    list-style: none;
    margin: 0;
    padding: 0;
    display: grid;
    gap: 8px;
  }
  .group {
    display: grid;
    gap: 10px;
    padding: 12px;
    border-radius: var(--radius-lg);
    background: var(--color-surface);
  }
  .group[aria-busy='true'] {
    opacity: 0.6;
  }
  .main {
    display: flex;
    align-items: center;
    gap: 12px;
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
  .small {
    font-size: 0.85rem;
  }
  .amount {
    font-weight: 800;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
    color: var(--color-danger);
  }
  .actions {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 8px;
  }
  .keep {
    min-height: 44px;
    padding: 0 12px;
    font-size: 0.85rem;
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
