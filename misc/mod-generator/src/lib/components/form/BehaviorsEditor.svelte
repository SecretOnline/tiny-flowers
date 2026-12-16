<script lang="ts">
  import {
    isSturdyPlacementBehavior,
    isTransformBehavior,
    type TransformBehavior,
  } from "../../types/behaviors";
  import StyledColorPicker from "../color-picker/StyledColorPicker.svelte";
  import Add from "../icons/Add.svelte";
  import Check from "../icons/Check.svelte";
  import Delete from "../icons/Delete.svelte";
  import Empty from "../icons/Empty.svelte";
  import WhenEditor from "./WhenEditor.svelte";

  interface Props {
    behaviors: unknown[];
    swatches?: string[];
  }

  let { behaviors = $bindable(), swatches }: Props = $props();
  const uid = $props.id();

  let isSturdy = $derived(behaviors.some(isSturdyPlacementBehavior));

  function setSturdy(value: boolean) {
    behaviors = behaviors.filter((b) => !isSturdyPlacementBehavior(b));
    if (value) {
      behaviors.push({ type: "sturdy_placement" });
    }
  }

  function addTransform() {
    behaviors.push({
      type: "transform",
      when: { type: "day_night", time: "day" },
      turns_into: "",
    } satisfies TransformBehavior);
  }

  function toHex(packed: number) {
    return `#${(packed & 0xffffff).toString(16).padStart(6, "0")}`;
  }
</script>

<div class="inline-group">
  <input
    type="checkbox"
    class="visually-hidden"
    id="sturdy-placement-{uid}"
    bind:checked={() => isSturdy, setSturdy}
  />
  <label class="button checkbox" for="sturdy-placement-{uid}">
    {#if isSturdy}
      <Check />
    {:else}
      <Empty />
    {/if}
  </label>
  <label for="sturdy-placement-{uid}">Sturdy placement</label>
</div>
<p>
  Allows this flower to be placed on any block that can support it, like Leaf
  Litter.
</p>

{#each behaviors as behavior, i (i)}
  {#if isTransformBehavior(behavior)}
    <div class="behavior input-group block-group">
      <div class="inline-group">
        <h5>Transform</h5>
        <button
          class="button icon-button color-delete"
          type="button"
          aria-label="Remove transformation"
          onclick={() => behaviors.splice(i, 1)}
        >
          <Delete />
        </button>
      </div>

      <label for="turns-into-{uid}-{i}">Turns into</label>
      <div class="inline-group">
        <input
          type="text"
          class="text-input"
          id="turns-into-{uid}-{i}"
          bind:value={behavior.turns_into}
          placeholder="your_mod_id:tiny_flower_id"
        />
      </div>

      <span class="label">When</span>
      <WhenEditor bind:when={behavior.when} />

      <div class="inline-group">
        <input
          type="checkbox"
          class="visually-hidden"
          id="particles-{uid}-{i}"
          bind:checked={
            () => behavior.particles !== undefined,
            (value) =>
              (behavior.particles = value
                ? { type: "trail", particle_color: 0xffffff }
                : undefined)
          }
        />
        <label class="button checkbox" for="particles-{uid}-{i}">
          {#if behavior.particles}
            <Check />
          {:else}
            <Empty />
          {/if}
        </label>
        <label for="particles-{uid}-{i}">Trail particles</label>
        {#if behavior.particles}
          {@const particles = behavior.particles}
          <StyledColorPicker
            bind:color={
              () => toHex(particles.particle_color),
              (value) => {
                if (value) {
                  particles.particle_color = parseInt(value.slice(1, 7), 16);
                }
              }
            }
            {swatches}
          />
        {/if}
      </div>

      <div class="inline-group">
        <input
          type="checkbox"
          class="visually-hidden"
          id="sounds-{uid}-{i}"
          bind:checked={
            () => behavior.sounds !== undefined,
            (value) =>
              (behavior.sounds = value
                ? { sound_event_long: "", sound_event_short: "" }
                : undefined)
          }
        />
        <label class="button checkbox" for="sounds-{uid}-{i}">
          {#if behavior.sounds}
            <Check />
          {:else}
            <Empty />
          {/if}
        </label>
        <label for="sounds-{uid}-{i}">Sounds</label>
      </div>
      {#if behavior.sounds}
        <label for="sound-long-{uid}-{i}">Sound on random tick</label>
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="sound-long-{uid}-{i}"
            bind:value={behavior.sounds.sound_event_long}
            placeholder="minecraft:block.eyeblossom.open_long"
          />
        </div>
        <label for="sound-short-{uid}-{i}">Sound on scheduled tick</label>
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="sound-short-{uid}-{i}"
            bind:value={behavior.sounds.sound_event_short}
            placeholder="minecraft:block.eyeblossom.open"
          />
        </div>
      {/if}
    </div>
  {:else if !isSturdyPlacementBehavior(behavior)}
    <div class="behavior input-group block-group">
      <div class="inline-group">
        <h5>Unsupported behavior</h5>
        <button
          class="button icon-button color-delete"
          type="button"
          aria-label="Remove behavior"
          onclick={() => behaviors.splice(i, 1)}
        >
          <Delete />
        </button>
      </div>
      <p>
        This behavior can't be edited here. It will be exported unchanged unless
        you remove it.
      </p>
      <pre>{JSON.stringify(behavior, null, 2)}</pre>
    </div>
  {/if}
{/each}

<div>
  <button class="button color-add" type="button" onclick={addTransform}>
    <Add /><span>Add transformation</span>
  </button>
</div>

<style>
  .behavior {
    background: white;
  }

  h5 {
    margin: 0;
    font-size: inherit;
    flex-grow: 1;
  }

  .label {
    font-weight: 600;
  }

  pre {
    margin: 0;
    overflow-x: auto;
  }
</style>
