<script lang="ts">
  import { getAbortSignal } from "svelte";
  import type { TextureCreate } from "../../types/state";
  import {
    COLOR_POSITIONS,
    getTemplateColor,
    renderTemplateTexture,
  } from "../../flowerbedTemplates";
  import { delay } from "../../util";
  import Brush from "../icons/Brush.svelte";
  import Close from "../icons/Close.svelte";

  interface Props {
    template: TextureCreate["template"];
    colors: TextureCreate["colors"];
    isEditorOpen?: boolean;
    onGenerate?: (file: File) => void;
  }

  let {
    template,
    colors = $bindable([]),
    isEditorOpen = $bindable(false),
    onGenerate,
  }: Props = $props();

  function getColor(index: number) {
    return getTemplateColor(template, colors, index);
  }

  let templatePositions = $derived(COLOR_POSITIONS[template] ?? []);

  $effect(() => {
    const signal = getAbortSignal();

    const positionsSnapshot = templatePositions;
    const colorsSnapshot = positionsSnapshot.map((_, i) => getColor(i));

    if (positionsSnapshot.length === 0) {
      return;
    }

    delay(100, signal).then(
      async () => {
        const loadingDelay = delay(150, signal);

        const file = await renderTemplateTexture(template, colorsSnapshot);

        loadingDelay.then(
          () => {
            if (!signal.aborted) {
              onGenerate?.(file);
            }
          },
          () => {},
        );
      },
      () => {},
    );
  });
</script>

{#if typeof window.OffscreenCanvas !== "undefined"}
  <div class="inline-group">
    {#if isEditorOpen}
      <button
        type="button"
        class="button"
        onclick={() => (isEditorOpen = false)}
      >
        <Close /><span>Close editor</span>
      </button>
    {:else}
      <button
        type="button"
        class="button"
        onclick={() => (isEditorOpen = true)}
      >
        <Brush /><span>Edit</span>
      </button>
    {/if}
  </div>
{/if}

<style>
  .button {
    width: 100%;
  }
</style>
