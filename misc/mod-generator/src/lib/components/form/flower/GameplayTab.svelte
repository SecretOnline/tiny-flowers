<script lang="ts">
  import type { CombinedFlowerData } from "../../../types/state";
  import Add from "../../icons/Add.svelte";
  import Check from "../../icons/Check.svelte";
  import Delete from "../../icons/Delete.svelte";
  import Empty from "../../icons/Empty.svelte";

  let { flower = $bindable() }: { flower: CombinedFlowerData } = $props();
  const uid = $props.id();
</script>

<div class="block-group">
  <div class="inline-group">
    <input
      type="checkbox"
      class="visually-hidden"
      id="can-be-potted-{uid}"
      bind:checked={flower.canBePotted}
    />
    <label class="button checkbox" for="can-be-potted-{uid}">
      {#if flower.canBePotted}
        <Check />
      {:else}
        <Empty />
      {/if}
    </label>
    <label for="can-be-potted-{uid}">Flower Pot?</label>
  </div>
  <p>Whether this flower type should be able to be placed in a Flower Pot.</p>
</div>

<div class="block-group input-group">
  <h4 class="input-group-heading">Can Survive On</h4>
  <ul class="input-list">
    {#each flower.canSurviveOn, i (i)}
      <li class="input-list-item inline-group">
        <input
          type="text"
          class="text-input"
          aria-label="Block or tag"
          bind:value={flower.canSurviveOn[i]}
        />
        <button
          class="button icon-button color-delete"
          type="button"
          aria-label="Remove block or tag"
          onclick={() => flower.canSurviveOn.splice(i, 1)}
        >
          <Delete />
        </button>
      </li>
    {/each}
  </ul>

  <div class="inline-group wrap">
    <button
      class="button color-add"
      type="button"
      onclick={() => flower.canSurviveOn.push("")}
    >
      <Add /><span>Add block or tag</span>
    </button>

    <button
      class="button color-add"
      type="button"
      onclick={() => flower.canSurviveOn.push("#tiny_flowers:supports_vegetation")}
    >
      <Add /><span>Add default tag</span>
    </button>
  </div>
</div>

<div class="block-group input-group">
  <h4 class="input-group-heading">Suspicious Stew Effects</h4>

  <table class="input-table">
    <thead>
      <tr>
        <th>Effect ID</th>
        <th>Duration (ticks)</th>
        <th class="delete-column"></th>
      </tr>
    </thead>
    <tbody>
      {#each flower.suspiciousStewEffects as effect, i (i)}
        <tr>
          <td>
            <label class="visually-hidden" for="effect-id-{uid}-{i}"
              >Effect ID</label
            >
            <div class="inline-group">
              <input
                type="text"
                class="text-input"
                id="effect-id-{uid}-{i}"
                bind:value={effect.id}
                placeholder="minecraft:effect_id"
              />
            </div>
          </td>
          <td>
            <label class="visually-hidden" for="effect-duration-{uid}-{i}"
              >Duration (ticks)</label
            >
            <div class="inline-group">
              <input
                type="number"
                class="text-input"
                id="effect-duration-{uid}-{i}"
                bind:value={effect.duration}
              />
            </div>
          </td>
          <td>
            <button
              class="button icon-button color-delete"
              type="button"
              aria-label="Remove effect"
              onclick={() => flower.suspiciousStewEffects.splice(i, 1)}
            >
              <Delete />
            </button>
          </td>
        </tr>
      {/each}
    </tbody>
  </table>

  <div>
    <button
      class="button color-add"
      type="button"
      onclick={() => flower.suspiciousStewEffects.push({ id: "", duration: 0 })}
    >
      <Add /><span>Add effect</span>
    </button>
  </div>
</div>

<style>
  .wrap {
    flex-wrap: wrap;
  }

  .input-table {
    width: 100%;
  }

  .delete-column {
    width: 28px;
  }
</style>
