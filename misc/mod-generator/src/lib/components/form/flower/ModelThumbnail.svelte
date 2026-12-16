<script lang="ts">
  import type { ModelPreset } from "../../../flowers";

  let { preset }: { preset: ModelPreset } = $props();

  const heights: Record<number, number[]> = {
    1: [20],
    2: [16, 29],
    3: [12, 23, 34],
  };
  let flat = $derived(preset.stem === "none");
  let layers = $derived(flat ? [3] : heights[preset.layers]);
  let stemColor = $derived(preset.stem === "custom" ? "#9a6b2f" : "#4a8f3a");
  let stems = $derived(preset.stem === "single" ? [32] : [22, 32, 42]);
  const petals = ["#e58ab5", "#f0a63c", "#d9534f"];
</script>

<svg viewBox="0 0 64 56" aria-hidden="true">
  <path d="M32 34 60 44 32 54 4 44Z" fill="#cfe3b8" stroke="#9db47f" />
  {#if !flat}
    {#each stems as x}
      <path
        d="M{x} 46V{46 - layers[layers.length - 1]}"
        stroke={stemColor}
        stroke-width="2.5"
      />
    {/each}
  {/if}
  {#each layers as height, i}
    <path
      transform="translate(0 {-height})"
      d="M32 34 60 44 32 54 4 44Z"
      fill={flat ? "#b98a4b" : petals[i]}
      fill-opacity="0.75"
      stroke="#0005"
    />
  {/each}
</svg>

<style>
  svg {
    width: 64px;
    height: 56px;
    flex-shrink: 0;
  }
</style>
