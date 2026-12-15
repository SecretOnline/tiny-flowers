<script lang="ts">
  import { getAbortSignal } from "svelte";
  import { pixelToPick, type PickedPixel } from "../../pixelPick";

  interface Props {
    file: File;
    active?: boolean;
    onPick?: (pixel: PickedPixel) => void;
  }

  let { file, active = false, onPick }: Props = $props();

  let canvasEl = $state<HTMLCanvasElement>();

  $effect(() => {
    const signal = getAbortSignal();
    const target = file;
    const canvas = canvasEl;
    if (!canvas) {
      return;
    }
    window
      .createImageBitmap(target)
      .then((bitmap) => {
        if (!signal.aborted) {
          canvas.width = bitmap.width;
          canvas.height = bitmap.height;
          const ctx = canvas.getContext("2d");
          ctx?.clearRect(0, 0, bitmap.width, bitmap.height);
          ctx?.drawImage(bitmap, 0, 0);
        }
        bitmap.close();
      })
      .catch(() => {});
  });

  function handleClick(event: MouseEvent) {
    if (!active || !canvasEl) {
      return;
    }
    const rect = canvasEl.getBoundingClientRect();
    const x = Math.floor(
      ((event.clientX - rect.left) / rect.width) * canvasEl.width,
    );
    const y = Math.floor(
      ((event.clientY - rect.top) / rect.height) * canvasEl.height,
    );
    const pixel = pixelToPick(canvasEl, x, y);
    if (pixel) {
      onPick?.(pixel);
    }
  }
</script>

<!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_noninteractive_element_interactions -->
<canvas
  bind:this={canvasEl}
  class={["original", active && "pickable"]}
  aria-label="Original"
  onclick={handleClick}
></canvas>

<style>
  .original {
    width: var(--preview-size, 128px);
    height: var(--preview-size, 128px);
    image-rendering: pixelated;
    background-color: #e9e9e9;
  }

  .pickable {
    cursor: crosshair;
  }
</style>
