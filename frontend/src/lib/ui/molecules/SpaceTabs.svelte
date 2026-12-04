<script lang="ts">
  import { toClassifyCount } from '../../toClassify'
  import { incomeTracking } from '../../householdSettings'
  import { badgeText } from '../atoms/badge'
  import { spaceOf, visibleEntries } from '../../navigation'
  import type { Section } from '../../route'

  // Sous-onglets de l'espace ouvert (ex. Argent : Budget · Récurrents), en pastilles sous l'en-tête.
  // Mobile seulement : sur grand écran, le menu latéral montre déjà tous les écrans.
  let { active, onselect }: { active: Section; onselect: (section: Section) => void } = $props()

  const space = $derived(spaceOf(active))
  const entries = $derived(visibleEntries(space, $incomeTracking === true))
</script>

{#if entries.length > 1}
  <!-- 4 écrans et plus sur un petit téléphone : seul l'écran ouvert montre son nom, les autres leur icône. -->
  <nav class="space-tabs" class:compact={entries.length >= 4} aria-label="Écrans de l'espace {space.label}">
    {#each entries as entry (entry.section)}
      {@const Icon = entry.icon}
      {@const current = entry.section === active}
      {@const count = entry.badge ? $toClassifyCount : 0}
      <button
        class:active={current}
        aria-current={current ? 'page' : undefined}
        aria-label={count > 0 ? `${entry.label}, ${count} à classer` : entry.label}
        title={entry.label}
        onclick={() => onselect(entry.section)}
      >
        <Icon size={16} strokeWidth={current ? 2.6 : 2.2} />
        <span class="label">{entry.label}</span>
        {#if count > 0}
          <span class="badge" aria-hidden="true">{badgeText(count)}</span>
        {/if}
      </button>
    {/each}
  </nav>
{/if}

<style>
  .space-tabs {
    display: flex;
    gap: 6px;
    padding: 4px;
    overflow-x: auto;
    scrollbar-width: none;
    background: var(--color-surface-muted);
    border-radius: 999px;
    align-self: flex-start;
    max-width: 100%;
  }
  button {
    flex: none;
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 40px;
    padding: 0 16px;
    border-radius: 999px;
    background: transparent;
    color: var(--color-text-muted);
    font-size: 0.9rem;
    font-weight: 700;
    box-shadow: none;
    transition:
      background-color 0.2s ease,
      color 0.2s ease,
      box-shadow 0.2s ease;
  }
  .badge {
    min-width: 20px;
    height: 20px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--color-primary);
    color: var(--color-on-primary);
    font-size: 0.72rem;
    font-weight: 800;
    line-height: 20px;
    text-align: center;
    font-variant-numeric: tabular-nums;
  }
  button.active {
    background: var(--color-surface);
    color: var(--color-primary-text);
    font-weight: 800;
    box-shadow: var(--shadow-sm);
  }
  @media (hover: hover) {
    button:not(.active):hover {
      filter: none;
      color: var(--color-text);
    }
  }
  /* Petit téléphone : trois onglets (Véhicules · Rappels · Projets) tiennent sans défiler. */
  @media (max-width: 420px) {
    .space-tabs {
      gap: 2px;
    }
    button {
      padding: 0 11px;
      gap: 5px;
    }
    .compact button:not(.active) .label {
      display: none;
    }
    .compact {
      align-self: stretch;
    }
    .compact button {
      flex: 1 1 auto;
      justify-content: center;
    }
  }
  @media (min-width: 900px) {
    .space-tabs {
      display: none;
    }
  }
</style>
