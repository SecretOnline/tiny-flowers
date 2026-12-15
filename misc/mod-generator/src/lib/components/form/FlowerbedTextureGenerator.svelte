<script lang="ts">
  import { getAbortSignal } from "svelte";
  import type { TextureCreate } from "../../types/state";
  import { delay } from "../../util";
  import StyledColorPicker from "../color-picker/StyledColorPicker.svelte";

  const TEXTURE_SIZE = 16;

  type ColorPositionsMap = Record<
    TextureCreate["template"],
    [number, number][][]
  >;

  const COLOR_POSITIONS: ColorPositionsMap = {
    tiny_flowers: [
      [
        [4, 0],
        [3, 1],
        [1, 4],
        [10, 4],
        [2, 5],
        [9, 5],
        [14, 9],
        [13, 10],
        [11, 12],
        [4, 13],
        [10, 13],
        [5, 14],
      ],
      [
        [5, 1],
        [4, 2],
        [0, 5],
        [11, 5],
        [1, 6],
        [10, 6],
        [15, 10],
        [14, 11],
        [12, 12],
        [13, 13],
        [3, 14],
        [10, 14],
        [4, 15],
        [11, 15],
      ],
      [
        [13, 1],
        [14, 2],
        [6, 5],
        [5, 6],
        [5, 8],
        [9, 8],
        [6, 9],
        [8, 9],
        [2, 10],
        [1, 11],
        [13, 14],
        [12, 15],
      ],
      [
        [12, 2],
        [13, 3],
        [7, 6],
        [6, 7],
        [4, 9],
        [10, 9],
        [5, 10],
        [9, 10],
        [3, 11],
        [2, 12],
      ],
      [
        [4, 1],
        [1, 5],
        [10, 5],
        [14, 10],
        [12, 13],
        [4, 14],
        [11, 14],
      ],
      [
        [13, 2],
        [6, 6],
        [5, 9],
        [9, 9],
        [2, 11],
        [11, 13],
        [12, 14],
      ],
    ],
    pink_petals: [
      [
        [4, 0],
        [3, 1],
        [5, 1],
        [4, 2],
        [3, 8],
        [4, 8],
        [5, 8],
        [4, 9],
        [14, 9],
        [1, 10],
        [7, 10],
        [13, 10],
        [15, 10],
        [1, 11],
        [2, 11],
        [6, 11],
        [7, 11],
        [14, 11],
        [1, 12],
        [7, 12],
        [11, 12],
        [12, 12],
        [4, 13],
        [10, 13],
        [3, 14],
        [4, 14],
        [5, 14],
        [10, 14],
      ],
      [
        [10, 0],
        [11, 0],
        [12, 0],
        [4, 1],
        [11, 1],
        [8, 2],
        [14, 2],
        [8, 3],
        [9, 3],
        [13, 3],
        [14, 3],
        [8, 4],
        [14, 4],
        [11, 5],
        [10, 6],
        [11, 6],
        [12, 6],
        [9, 8],
        [3, 9],
        [5, 9],
        [8, 9],
        [10, 9],
        [2, 10],
        [4, 10],
        [6, 10],
        [9, 10],
        [14, 10],
        [3, 11],
        [5, 11],
        [5, 12],
        [2, 12],
        [4, 12],
        [6, 12],
        [3, 13],
        [5, 13],
        [13, 13],
        [13, 14],
        [11, 15],
        [12, 15],
      ],
      [
        [10, 1],
        [12, 1],
        [9, 2],
        [11, 2],
        [13, 2],
        [10, 3],
        [12, 3],
        [1, 4],
        [9, 4],
        [11, 4],
        [13, 4],
        [0, 5],
        [2, 5],
        [10, 5],
        [12, 5],
        [1, 6],
        [9, 9],
        [11, 13],
        [12, 14],
      ],
      [
        [10, 2],
        [12, 2],
        [10, 4],
        [12, 4],
        [1, 5],
        [6, 5],
        [5, 6],
        [7, 6],
        [6, 7],
        [3, 10],
        [5, 10],
        [3, 12],
        [5, 12],
        [12, 13],
        [11, 14],
      ],
      [
        [11, 3],
        [6, 6],
        [4, 11],
      ],
    ],
  };

  interface Props {
    template: TextureCreate["template"];
    colors: TextureCreate["colors"];
    swatches?: string[];
    onGenerate?: (file: File) => void;
  }

  let { template, colors = $bindable([]), onGenerate, swatches }: Props = $props();

  const LIGHTEST_GREY = 0xe0;
  const DARKEST_GREY = 0x7b;

  function getDefaultColor(index: number, count: number): string {
    const t = count > 1 ? index / (count - 1) : 0;
    const value = Math.round(LIGHTEST_GREY + (DARKEST_GREY - LIGHTEST_GREY) * t);
    return `#${value.toString(16).padStart(2, "0").repeat(3)}`.toUpperCase();
  }

  function getColor(index: number): string {
    return colors[index] ?? getDefaultColor(index, templatePositions.length);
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

        const canvas = new OffscreenCanvas(TEXTURE_SIZE, TEXTURE_SIZE);
        const ctx = canvas.getContext("2d");
        if (!ctx) {
          throw new Error("Unable to get canvas context");
        }

        for (const [i, positions] of positionsSnapshot.entries()) {
          ctx.fillStyle = colorsSnapshot[i];
          for (const [x, y] of positions) {
            ctx.fillRect(x, y, 1, 1);
          }
        }

        const png = await canvas.convertToBlob({ type: "image/png" });
        const file = new File([png], "icon.png", { type: "image/png" });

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
  <div class="inline-group color-picker-list">
    {#each templatePositions, i (i)}
      <StyledColorPicker
        bind:color={() => getColor(i), (value) => (colors[i] = value)}
        {swatches}
      />
    {/each}
  </div>
{/if}

<style>
  .color-picker-list {
    gap: 0.25rem;
  }
</style>
