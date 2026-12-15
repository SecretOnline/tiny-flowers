<script lang="ts">
  import {
    COLOR_POSITIONS,
    getTemplateColor,
    TEXTURE_SIZE,
  } from "../../flowerbedTemplates";
  import { pixelToPick, type PickedPixel } from "../../pixelPick";
  import type { TextureCreate } from "../../types/state";
  import StyledColorPicker from "../color-picker/StyledColorPicker.svelte";
  import Colorize from "../icons/Colorize.svelte";
  import OriginalPicker from "./OriginalPicker.svelte";

  interface Props {
    template: TextureCreate["template"];
    colors: TextureCreate["colors"];
    original?: File;
    swatches?: string[];
  }

  let { template, colors = $bindable([]), original, swatches }: Props = $props();

  let templatePositions = $derived(COLOR_POSITIONS[template] ?? []);
  let pickingIndex = $state<number>();
  let canvasEl = $state<HTMLCanvasElement>();

  $effect(() => {
    const ctx = canvasEl?.getContext("2d");
    if (!ctx) {
      return;
    }
    ctx.clearRect(0, 0, TEXTURE_SIZE, TEXTURE_SIZE);
    for (const [i, positions] of templatePositions.entries()) {
      ctx.fillStyle = getTemplateColor(template, colors, i);
      for (const [x, y] of positions) {
        ctx.fillRect(x, y, 1, 1);
      }
    }
  });

  function handleCanvasClick(event: MouseEvent) {
    if (pickingIndex === undefined) {
      return;
    }
    const rect = canvasEl!.getBoundingClientRect();
    const x = Math.floor(((event.clientX - rect.left) / rect.width) * TEXTURE_SIZE);
    const y = Math.floor(((event.clientY - rect.top) / rect.height) * TEXTURE_SIZE);
    const pixel = pixelToPick(canvasEl!, x, y);
    if (pixel) {
      applyPick(pixel);
    }
  }

  function applyPick(pixel: PickedPixel) {
    if (pixel.transparent || pickingIndex === undefined) {
      return;
    }
    colors[pickingIndex] = pixel.hex;
  }
</script>

<div class="editor">
  <div class="editor-colors">
    {#each templatePositions, i (i)}
      <div class="color-row">
        <StyledColorPicker
          bind:color={
            () => getTemplateColor(template, colors, i),
            (value) => (colors[i] = value)
          }
          {swatches}
        />
        <button
          type="button"
          class={["button icon-button", pickingIndex !== i && "color-disabled"]}
          aria-label="Pick colour {i + 1} from image"
          onclick={() => (pickingIndex = pickingIndex === i ? undefined : i)}
        >
          <Colorize />
        </button>
      </div>
    {/each}
  </div>
  <div class="editor-canvas">
    <canvas
      bind:this={canvasEl}
      class={["canvas", pickingIndex !== undefined && "picking"]}
      width={TEXTURE_SIZE}
      height={TEXTURE_SIZE}
      onclick={handleCanvasClick}
    ></canvas>
    {#if original}
      <OriginalPicker
        file={original}
        active={pickingIndex !== undefined}
        onPick={applyPick}
      />
    {/if}
  </div>
</div>

<style>
  .editor {
    display: flex;
    flex-wrap: wrap;
    gap: 1rem;
    align-items: flex-start;
  }

  .editor-colors {
    display: flex;
    flex-direction: column;
    gap: 0.25rem;
  }

  .color-row {
    display: flex;
    align-items: center;
    gap: 0.25rem;
  }

  .editor-canvas {
    display: flex;
    gap: 0.5rem;
    align-items: center;
  }

  .canvas {
    background:
      linear-gradient(45deg, #eee 25%, #0000 25%, #0000 75%, #eee 75%) 0 0 /
        20px 20px,
      linear-gradient(45deg, #eee 25%, #0000 25%, #0000 75%, #eee 75%) 10px 10px /
        20px 20px,
      #fff;
    box-shadow: 0 0 10px #0004;
    width: 320px;
    height: 320px;
    image-rendering: pixelated;
    cursor: default;
  }

  .canvas.picking {
    cursor: crosshair;
  }
</style>
