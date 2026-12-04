<script lang="ts">
  import { X } from '@lucide/svelte'
  import type { Snippet } from 'svelte'
  import { isTouchScreen } from '../../device'

  // Fenêtre modale : panneau qui monte du bas sur mobile, fenêtre centrée sur grand écran.
  // Repose sur <dialog> du navigateur : le focus reste dedans, Échap ferme, et le focus revient à l'ouvreur.
  // Le contenu n'existe que pendant l'ouverture : un formulaire repart de zéro à chaque fois.
  let {
    open = $bindable(false),
    title,
    onclose,
    children,
    footer,
  }: {
    open: boolean
    title: string
    onclose?: () => void
    children: Snippet
    footer?: Snippet
  } = $props()

  const titleId = $props.id()
  let dialog: HTMLDialogElement | undefined = $state()

  $effect(() => {
    if (open && dialog && !dialog.open) {
      dialog.showModal()
      // Au clavier et à la souris : champ principal (marqué data-autofocus) prêt à la saisie.
      // Sur écran tactile : pas de focus dans un champ (le clavier cacherait le haut de la fenêtre) ;
      // le panneau prend le focus, sans défilement, et la fenêtre s'ouvre toujours sur son haut.
      const field = isTouchScreen() ? null : dialog.querySelector<HTMLElement>('[data-autofocus]')
      const target = field ?? dialog.querySelector<HTMLElement>('.panel')
      target?.focus({ preventScroll: true })
      dialog.querySelector('.body')?.scrollTo({ top: 0 })
    } else if (!open && dialog?.open) {
      dialog.close()
    }
  })

  // Fermeture par Échap, par le bouton ou par le code : un seul point de sortie.
  function closed() {
    open = false
    onclose?.()
  }

  // Un clic sur le fond assombri (hors du panneau) ferme la fenêtre.
  function clickOutside(event: MouseEvent) {
    if (event.target === dialog) {
      open = false
    }
  }
</script>

<dialog bind:this={dialog} class="modal" aria-labelledby={titleId} onclose={closed} onclick={clickOutside}>
  {#if open}
    <div class="panel" tabindex="-1">
      <div class="handle" aria-hidden="true"></div>
      <header>
        <h2 id={titleId}>{title}</h2>
        <button class="icon ghost" aria-label="Fermer" onclick={() => (open = false)}>
          <X size={18} strokeWidth={2.4} />
        </button>
      </header>
      <div class="body">
        {@render children()}
      </div>
      {#if footer}
        <footer>{@render footer()}</footer>
      {/if}
    </div>
  {/if}
</dialog>

<style>
  .modal {
    border: none;
    padding: 0;
    background: var(--color-surface);
    color: var(--color-text);
    /* Mobile : collé en bas, toute la largeur. */
    margin: auto 0 0;
    width: 100%;
    max-width: 100%;
    max-height: 92dvh;
    border-radius: 28px 28px 0 0;
    /* Rien ne dépasse sur les côtés : pas de défilement horizontal (iPhone). */
    overflow: hidden;
  }
  /* Fenêtre ouverte : la page derrière ne défile plus (sinon l'iPhone la fait glisser sous la fenêtre). */
  :global(html:has(dialog.modal[open])) {
    overflow: hidden;
  }
  .modal::backdrop {
    background: var(--color-backdrop);
  }
  /* Ouverture : le panneau monte du bas (mobile), le fond s'assombrit en fondu. */
  .modal[open] {
    animation: sheet-in 0.28s cubic-bezier(0.2, 0.8, 0.2, 1);
  }
  .modal[open]::backdrop {
    animation: backdrop-in 0.2s ease-out;
  }
  @keyframes sheet-in {
    from {
      transform: translateY(100%);
    }
  }
  @keyframes pop-in {
    from {
      opacity: 0;
      transform: translateY(8px) scale(0.97);
    }
  }
  @keyframes backdrop-in {
    from {
      opacity: 0;
    }
  }
  @media (prefers-reduced-motion: reduce) {
    .modal[open],
    .modal[open]::backdrop {
      animation: none;
    }
  }
  .panel {
    display: flex;
    flex-direction: column;
    max-height: 92dvh;
    padding: 10px 20px calc(20px + env(safe-area-inset-bottom));
    gap: 16px;
  }
  .panel:focus {
    outline: none;
  }
  .handle {
    align-self: center;
    width: 44px;
    height: 5px;
    border-radius: 3px;
    background: var(--color-border);
  }
  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }
  header h2 {
    font-size: 1.25rem;
  }
  header button {
    background: var(--color-surface-muted);
    box-shadow: none;
  }
  .body {
    overflow-x: hidden;
    overflow-y: auto;
    /* Le défilement reste dans la fenêtre, sans entraîner la page ; seulement vertical au doigt. */
    overscroll-behavior: contain;
    touch-action: pan-y;
    display: grid;
    gap: 16px;
  }
  footer {
    display: flex;
    gap: 12px;
    flex-wrap: wrap;
  }
  footer :global(button) {
    flex: 1 1 140px;
  }

  @media (min-width: 900px) {
    .modal {
      margin: auto;
      width: min(520px, 92vw);
      border-radius: var(--radius-xl);
    }
    /* Grand écran : fenêtre centrée qui apparaît en fondu, avec un léger grossissement. */
    .modal[open] {
      animation: pop-in 0.2s ease-out;
    }
    .handle {
      display: none;
    }
    .panel {
      padding: 20px 24px 24px;
      max-height: 86dvh;
    }
  }
</style>
