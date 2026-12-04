<script lang="ts">
  import { Check, Repeat } from '@lucide/svelte'
  import type { Category, ClassificationGroup } from '../../api/types'
  import { confidenceLabel, guessReason } from '../../classification'
  import { formatCents } from '../../money'
  import { displayName } from '../../text'
  import { formatDay } from '../../vehicles'
  import TextDialog from '../../ui/molecules/TextDialog.svelte'

  // Un commerçant à classer : la proposition de l'appli en un toucher, une autre catégorie, ou « Laisser en Autre ».
  // Proposition à vérifier d'un import : la catégorie actuelle est à confirmer ou à changer.
  let {
    group,
    choices,
    categoryName,
    busy,
    disabled,
    guessIsOther,
    onclassify,
    oncreate,
  }: {
    group: ClassificationGroup
    choices: Category[]
    categoryName: (id: string | null) => string
    busy: boolean
    disabled: boolean
    /** La proposition est « Autre » (commerçant laissé en Autre) : rien à proposer. */
    guessIsOther: boolean
    /** Catégorie choisie, ou null pour laisser en « Autre ». */
    onclassify: (categoryId: string | null) => void
    /** Nouvelle catégorie à créer, puis à remplir avec ce commerçant. */
    oncreate: (name: string) => void
  } = $props()

  const NEW = '__new'
  let creating = $state(false)

  const name = $derived(displayName(group.label ?? group.key))
  // Nom suggéré pour une nouvelle catégorie (famille reconnue), seulement si le foyer ne l'a pas déjà.
  const familyHint = $derived(
    group.family && !choices.some((c) => c.name.toLocaleLowerCase('fr') === group.family?.toLocaleLowerCase('fr'))
      ? group.family
      : null,
  )
  const proposed = $derived(guessIsOther ? null : group.guess.categoryId)
  const level = $derived(group.toReview ? 'À vérifier' : confidenceLabel(group.guess.confidence))
  const reason = $derived(
    proposed && !group.toReview
      ? group.monthly && !group.guess.word
        ? 'Revient chaque mois : un abonnement ?'
        : guessReason(group.guess, categoryName(proposed))
      : null,
  )
</script>

<div class="group" aria-busy={busy}>
  <div class="main">
    <div class="text">
      <strong>{name}</strong>
      <span class="muted small">
        {group.count} opération{group.count > 1 ? 's' : ''} · dernière le {formatDay(group.lastDay)}
        {#if group.monthly}· <span class="monthly"><Repeat size={12} strokeWidth={2.6} /> chaque mois</span>{/if}
      </span>
    </div>
    <span class="amount">−{formatCents(group.totalCents)}</span>
  </div>

  {#if proposed && level}
    <p class="proposal">
      <span class="level" class:check={group.toReview || group.guess.confidence === 'CHECK'}>{level}</span>
      <span class="muted small">
        {group.toReview ? `Classée en ${categoryName(proposed)} à l'import : est-ce juste ?` : reason}
      </span>
    </p>
  {/if}

  <div class="actions" class:with-proposal={proposed}>
    {#if proposed}
      <button class="soft accept" {disabled} onclick={() => onclassify(proposed)}>
        <Check size={16} strokeWidth={2.6} />
        <span>{group.toReview ? 'Confirmer' : 'Ranger en'} {categoryName(proposed)}</span>
      </button>
    {/if}
    <select
      class:wide={group.toReview}
      aria-label="Catégorie de {name}"
      {disabled}
      onchange={(e) => {
        const select = e.currentTarget as HTMLSelectElement
        if (select.value === NEW) {
          select.value = ''
          creating = true
        } else if (select.value) {
          onclassify(select.value)
        }
      }}
    >
      <option value="">{proposed ? 'Autre catégorie…' : 'Choisir une catégorie…'}</option>
      <option value={NEW}>+ Nouvelle catégorie{familyHint ? ` (${familyHint})` : ''}…</option>
      {#each choices.filter((c) => c.id !== proposed) as category (category.id)}
        <option value={category.id}>{displayName(category.name)}</option>
      {/each}
    </select>
    {#if !group.toReview}
      <button class="ghost keep" {disabled} onclick={() => onclassify(null)}>Laisser en Autre</button>
    {/if}
  </div>
</div>

<TextDialog
  bind:open={creating}
  title="Nouvelle catégorie"
  label="Nom de la catégorie pour {name}"
  initial={familyHint ?? ''}
  maxlength={40}
  submitLabel="Créer et ranger"
  onsubmit={oncreate}
/>

<style>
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
  .monthly {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    color: var(--color-primary-text);
    font-weight: 700;
  }
  .amount {
    font-weight: 800;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
    color: var(--color-danger);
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
  .actions {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 8px;
  }
  .actions.with-proposal {
    grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  }
  .wide {
    grid-column: 1 / -1;
  }
  .accept {
    grid-column: 1 / -1;
    min-height: 44px;
    justify-content: flex-start;
    gap: 8px;
    padding: 0 14px;
    background: var(--color-primary);
    color: var(--color-on-primary);
    font-weight: 800;
  }
  .accept span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .keep {
    min-height: 44px;
    padding: 0 12px;
    font-size: 0.85rem;
  }
</style>
