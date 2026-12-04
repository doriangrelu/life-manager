<script lang="ts">
  import { Search, X } from '@lucide/svelte'
  import type { Category } from '../../api/types'
  import { displayName } from '../../text'

  // Recherche (libellé, catégorie, montant, personne) et filtre par catégorie des opérations du mois.
  let {
    query = $bindable(''),
    categoryId = $bindable<string | null>(null),
    categories,
    incomeCategories = [],
  }: {
    query?: string
    categoryId?: string | null
    /** Catégories de dépenses proposées dans le filtre. */
    categories: Category[]
    /** Catégories de rentrées (vide sans suivi des rentrées). */
    incomeCategories?: Category[]
  } = $props()

  const chosen = $derived([...categories, ...incomeCategories].find((c) => c.id === categoryId) ?? null)
</script>

<div class="bar">
  <label class="search">
    <Search size={18} strokeWidth={2.4} aria-hidden="true" />
    <span class="sr-only">Rechercher une opération</span>
    <input type="search" placeholder="Rechercher : libellé, montant…" bind:value={query} enterkeyhint="search" />
  </label>
  <label class="category">
    <span class="sr-only">Filtrer par catégorie</span>
    <select
      value={categoryId ?? ''}
      onchange={(e) => (categoryId = (e.currentTarget as HTMLSelectElement).value || null)}
    >
      <option value="">Toutes les catégories</option>
      {#if incomeCategories.length === 0}
        {#each categories as category (category.id)}
          <option value={category.id}>{displayName(category.name)}</option>
        {/each}
      {:else}
        <optgroup label="Dépenses">
          {#each categories as category (category.id)}
            <option value={category.id}>{displayName(category.name)}</option>
          {/each}
        </optgroup>
        <optgroup label="Rentrées">
          {#each incomeCategories as category (category.id)}
            <option value={category.id}>{displayName(category.name)}</option>
          {/each}
        </optgroup>
      {/if}
    </select>
  </label>
</div>
{#if chosen}
  <button type="button" class="active-filter" onclick={() => (categoryId = null)} aria-label="Retirer le filtre {displayName(chosen.name)}">
    {displayName(chosen.name)} <X size={15} strokeWidth={2.6} aria-hidden="true" />
  </button>
{/if}

<style>
  .bar {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 8px;
  }
  @media (min-width: 560px) {
    .bar {
      grid-template-columns: minmax(0, 3fr) minmax(0, 2fr);
    }
  }
  .search {
    position: relative;
    display: flex;
    align-items: center;
    color: var(--color-text-muted);
  }
  .search :global(svg) {
    position: absolute;
    left: 14px;
    pointer-events: none;
  }
  .search input {
    width: 100%;
    padding-left: 42px;
  }
  .category select {
    width: 100%;
  }
  .active-filter {
    justify-self: start;
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 34px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--color-primary);
    color: var(--color-on-primary);
    font-size: 0.85rem;
    font-weight: 800;
  }
  .sr-only {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip: rect(0 0 0 0);
    white-space: nowrap;
  }
</style>
