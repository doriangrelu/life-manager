<script lang="ts">
  import { Check, Sparkles, Trash2, Zap } from '@lucide/svelte'
  import { onMount } from 'svelte'
  import { flip } from 'svelte/animate'
  import { fade } from 'svelte/transition'
  import {
    applySuggestion,
    changeRule,
    classifyMerchant,
    classifyMerchantInto,
    deleteRule,
    getClassification,
    listCategories,
  } from '../../api/budgetApi'
  import type { Category, Classification, ClassificationGroup, LearnedRule } from '../../api/types'
  import { matchesMerchant, overallPercent } from '../../classification'
  import { toClassifyCount } from '../../toClassify'
  import { listMove, ms, rise } from '../../motion'
  import { displayName } from '../../text'
  import { formatDay } from '../../vehicles'
  import ConfirmDialog from '../../ui/molecules/ConfirmDialog.svelte'
  import Segmented from '../../ui/molecules/Segmented.svelte'
  import Skeleton from '../../ui/atoms/Skeleton.svelte'
  import ClassificationRun from './ClassificationRun.svelte'
  import GroupCard from './GroupCard.svelte'

  // Sous-onglet « Classement » de l'espace Argent : opérations à classer en tout temps, ce que l'appli a appris
  // (règles par commerçant, taux de réussite des imports) et suggestions de catégories. Tout reste dans le foyer :
  // le petit modèle qui propose les catégories tourne sur le serveur de l'appli, rien n'est envoyé ailleurs.
  let { householdId }: { householdId: string } = $props()

  const SHOWN_RULES = 30

  let data = $state<Classification | null>(null)
  let categories = $state<Category[]>([])
  let error = $state<string | null>(null)
  let busyKey = $state<string | null>(null)
  let part = $state('todo')
  let ruleQuery = $state('')
  let allRules = $state(false)
  let ruleToDelete = $state<LearnedRule | null>(null)
  let confirmOpen = $state(false)
  let running = $state(false)

  const groups = $derived(data?.groups ?? [])
  const toClassify = $derived(groups.reduce((sum, g) => sum + g.count, 0))
  const suggestions = $derived(data?.suggestions ?? [])
  const percent = $derived(overallPercent(data?.imports ?? []))
  const rules = $derived(
    (data?.rules ?? []).filter((rule) => matchesMerchant(rule.key, ruleQuery)),
  )
  const shownRules = $derived(allRules ? rules : rules.slice(0, SHOWN_RULES))
  const choices = $derived(categories.filter((c) => !c.archived && !isOther(c)))
  const otherId = $derived(categories.find(isOther)?.id ?? null)
  const parts = $derived([
    { value: 'todo', label: toClassify > 0 ? `À classer (${toClassify})` : 'À classer' },
    { value: 'learned', label: 'Appris' },
    { value: 'suggestions', label: suggestions.length > 0 ? `Suggestions (${suggestions.length})` : 'Suggestions' },
  ])

  function isOther(category: Category): boolean {
    return category.name.toLocaleLowerCase('fr') === 'autre'
  }

  function categoryName(id: string | null): string {
    const found = categories.find((c) => c.id === id)
    return found ? displayName(found.name) : 'Catégorie supprimée'
  }

  async function load() {
    try {
      const [loaded, loadedCategories] = await Promise.all([getClassification(householdId), listCategories(householdId)])
      data = loaded
      categories = loadedCategories
      toClassifyCount.set(loaded.groups.reduce((sum, g) => sum + g.count, 0))
      error = null
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    }
  }
  onMount(load)

  // Une action à la fois ; la vue est relue ensuite (propositions et suggestions changent avec chaque réponse).
  async function act(key: string, action: () => Promise<unknown>) {
    busyKey = key
    error = null
    try {
      await action()
      await load()
    } catch (e) {
      error = e instanceof Error ? e.message : String(e)
    } finally {
      busyKey = null
    }
  }

  const classify = (group: ClassificationGroup, categoryId: string | null) =>
    act(group.key, () => classifyMerchant(householdId, group.key, categoryId))

  function askDelete(rule: LearnedRule) {
    ruleToDelete = rule
    confirmOpen = true
  }
</script>

<div class="stack">
  <h1>Classement</h1>

  {#if error}
    <p class="error" role="alert">{error}</p>
  {/if}

  {#if !data && !error}
    <Skeleton variant="cards" count={3} />
  {:else if data}
    <Segmented label="Partie du classement" hideLabel options={parts} bind:value={part} />

    {#if part === 'todo'}
      <section class="stack" in:rise>
        <p class="muted intro">
          {#if toClassify > 0}
            Les dépenses restées en « Autre » et les propositions à vérifier, par commerçant. Un choix classe toutes
            ses opérations et sert aux prochains imports.
          {:else}
            Tout est classé. Les prochaines opérations en « Autre » apparaîtront ici.
          {/if}
        </p>
        {#if groups.length > 1}
          <button class="run" disabled={busyKey !== null} onclick={() => (running = true)}>
            <Zap size={18} strokeWidth={2.4} />
            <span>Classer à la chaîne ({groups.length} commerçants)</span>
          </button>
        {/if}
        <ul class="groups">
          {#each groups as group (group.key)}
            <li animate:flip={listMove} out:fade={{ duration: ms(150) }}>
              <GroupCard
                {group}
                {choices}
                {categoryName}
                busy={busyKey === group.key}
                disabled={busyKey !== null}
                guessIsOther={group.guess.categoryId !== null && group.guess.categoryId === otherId}
                onclassify={(categoryId) => classify(group, categoryId)}
                oncreate={(name) => act(group.key, () => classifyMerchantInto(householdId, group.key, name))}
              />
            </li>
          {/each}
        </ul>
      </section>
    {:else if part === 'learned'}
      <section class="card stack" in:rise>
        <h2>Taux de réussite</h2>
        {#if percent === null}
          <p class="muted">Le taux apparaîtra après le prochain relevé importé.</p>
        {:else}
          <p class="rate"><strong>{percent} %</strong> <span class="muted">des propositions gardées telles quelles</span></p>
          <ul class="imports">
            {#each data.imports as feedback (feedback.importedAt)}
              <li>
                <span>Import du {formatDay(feedback.importedAt.slice(0, 10))}</span>
                <span class="muted">{feedback.accepted} / {feedback.proposed} · {feedback.percent} %</span>
              </li>
            {/each}
          </ul>
        {/if}
        <p class="muted small">
          L'appli apprend des mots des libellés de toutes vos dépenses classées : une boulangerie jamais vue est
          proposée comme les autres. Rien ne sort de l'appli.
        </p>
      </section>

      <section class="card stack" in:rise>
        <h2>Règles par commerçant</h2>
        {#if data.rules.length === 0}
          <p class="muted">Aucune règle pour l'instant : chaque commerçant classé une fois en devient une.</p>
        {:else}
          <p class="muted small">Changer une règle vaut pour les prochains imports ; les opérations déjà classées ne bougent pas.</p>
          {#if data.rules.length > 8}
            <input type="search" placeholder="Chercher un commerçant" aria-label="Chercher un commerçant" bind:value={ruleQuery} />
          {/if}
          <ul class="rules">
            {#each shownRules as rule (rule.key)}
              <li aria-busy={busyKey === rule.key}>
                <span class="rule-name">{displayName(rule.key)}</span>
                <select
                  aria-label="Catégorie de {displayName(rule.key)}"
                  value={rule.categoryId}
                  disabled={busyKey !== null}
                  onchange={(e) => {
                    const value = (e.currentTarget as HTMLSelectElement).value
                    act(rule.key, () => changeRule(householdId, rule.key, value))
                  }}
                >
                  {#if otherId}<option value={otherId}>Laissé en Autre</option>{/if}
                  {#each choices as category (category.id)}
                    <option value={category.id}>{displayName(category.name)}</option>
                  {/each}
                  {#if !categories.some((c) => c.id === rule.categoryId)}
                    <option value={rule.categoryId}>Catégorie supprimée</option>
                  {/if}
                </select>
                <button
                  class="icon ghost"
                  aria-label="Oublier la règle {displayName(rule.key)}"
                  title="Oublier"
                  disabled={busyKey !== null}
                  onclick={() => askDelete(rule)}
                >
                  <Trash2 size={18} />
                </button>
              </li>
            {/each}
          </ul>
          {#if rules.length > SHOWN_RULES && !allRules}
            <button class="link" onclick={() => (allRules = true)}>Voir les {rules.length} règles</button>
          {/if}
        {/if}
      </section>
    {:else}
      <section class="stack" in:rise>
        {#if suggestions.length === 0}
          <div class="card">
            <p class="muted">
              Pas de suggestion pour l'instant. Quand plusieurs opérations à classer se ressemblent (bricolage, sport,
              santé, voyages…), l'appli propose une catégorie et y range les opérations d'un toucher.
            </p>
          </div>
        {:else}
          {#each suggestions as suggestion (suggestion.family)}
            <div class="card suggestion" aria-busy={busyKey === suggestion.family}>
              <span class="bubble" aria-hidden="true"><Sparkles size={18} /></span>
              <div class="text">
                <strong>
                  {suggestion.count} opération{suggestion.count > 1 ? 's' : ''} ressemble{suggestion.count > 1 ? 'nt' : ''}
                  à : {suggestion.family}
                </strong>
                <span class="muted small">{suggestion.merchants.map(displayName).join(', ')}{suggestion.count > suggestion.merchants.length ? '…' : ''}</span>
              </div>
              <button
                class="soft"
                disabled={busyKey !== null}
                onclick={() => act(suggestion.family, () => applySuggestion(householdId, suggestion.family))}
              >
                <Check size={16} />
                {suggestion.existingCategoryId
                  ? `Ranger dans « ${categoryName(suggestion.existingCategoryId)} »`
                  : `Créer « ${suggestion.family} »`}
              </button>
            </div>
          {/each}
        {/if}
      </section>
    {/if}
  {/if}
</div>

{#if running && data}
  <ClassificationRun
    {householdId}
    groups={data.groups}
    rules={data.rules}
    {categories}
    onclose={(changed) => {
      running = false
      if (changed) load()
    }}
  />
{/if}

<ConfirmDialog
  bind:open={confirmOpen}
  title="Oublier cette règle ?"
  message={ruleToDelete
    ? `Les prochaines opérations « ${displayName(ruleToDelete.key)} » seront de nouveau proposées par l'appli. Rien ne change pour celles déjà classées.`
    : ''}
  confirmLabel="Oublier"
  onconfirm={() => {
    const rule = ruleToDelete
    if (rule) act(rule.key, () => deleteRule(householdId, rule.key))
  }}
/>

<style>
  .intro {
    margin: 0;
    font-size: 0.9rem;
  }
  .small {
    font-size: 0.85rem;
  }
  .run {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-height: 48px;
    background: var(--color-primary);
    color: var(--color-on-primary);
    font-weight: 800;
  }
  .groups,
  .imports,
  .rules {
    list-style: none;
    margin: 0;
    padding: 0;
    display: grid;
    gap: 8px;
  }
  .rate {
    margin: 0;
    display: flex;
    align-items: baseline;
    flex-wrap: wrap;
    gap: 8px;
  }
  .rate strong {
    font-size: 1.8rem;
    font-weight: 800;
    color: var(--color-primary-text);
    font-variant-numeric: tabular-nums;
  }
  .imports li {
    display: flex;
    justify-content: space-between;
    gap: 12px;
    font-size: 0.9rem;
    font-variant-numeric: tabular-nums;
  }
  .rules li {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr) auto;
    align-items: center;
    gap: 8px;
  }
  .rules li[aria-busy='true'] {
    opacity: 0.6;
  }
  .rule-name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-weight: 700;
  }
  .suggestion {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr);
    align-items: center;
    gap: 12px;
  }
  .suggestion button {
    grid-column: 1 / -1;
    justify-self: start;
  }
  .suggestion[aria-busy='true'] {
    opacity: 0.6;
  }
  .bubble {
    display: grid;
    place-items: center;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    background: var(--color-primary-soft);
    color: var(--color-on-primary-soft);
  }
  .text {
    display: grid;
    gap: 2px;
    min-width: 0;
  }
</style>
