<script lang="ts">
  import {
    MOON_PHASES,
    PRECIPITATIONS,
    TIMES,
    type When,
  } from "../../types/behaviors";
  import Add from "../icons/Add.svelte";
  import Delete from "../icons/Delete.svelte";
  import WhenEditor from "./WhenEditor.svelte";

  const TYPES: Record<When["type"], string> = {
    day_night: "Time of day",
    precipitation: "Weather",
    moon_phase: "Moon phase",
    not: "Not",
    and: "All of",
    or: "Any of",
  };

  interface Props {
    when: When;
    onRemove?: () => void;
  }

  let { when = $bindable(), onRemove }: Props = $props();

  function defaultCondition(): When {
    return { type: "day_night", time: "day" };
  }

  function changeType(type: When["type"]) {
    const current = $state.snapshot(when) as When;
    switch (type) {
      case "not":
        when = { type, condition: current };
        break;
      case "and":
      case "or":
        when = {
          type,
          conditions:
            current.type === "and" || current.type === "or"
              ? current.conditions
              : [current],
        };
        break;
      case "day_night":
        when = { type, time: "day" };
        break;
      case "precipitation":
        when = { type, precipitation: "any" };
        break;
      case "moon_phase":
        when = { type, phase: "full_moon" };
        break;
    }
  }
</script>

<div class="when block-group">
  <div class="inline-group">
    <select
      class="button"
      aria-label="Condition type"
      bind:value={() => when.type, changeType}
    >
      {#each Object.entries(TYPES) as [value, label] (value)}
        <option {value}>{label}</option>
      {/each}
    </select>

    {#if when.type === "day_night"}
      <select class="button" aria-label="Time of day" bind:value={when.time}>
        {#each Object.entries(TIMES) as [value, label] (value)}
          <option {value}>{label}</option>
        {/each}
      </select>
    {:else if when.type === "precipitation"}
      <select
        class="button"
        aria-label="Weather"
        bind:value={when.precipitation}
      >
        {#each Object.entries(PRECIPITATIONS) as [value, label] (value)}
          <option {value}>{label}</option>
        {/each}
      </select>
    {:else if when.type === "moon_phase"}
      <select class="button" aria-label="Moon phase" bind:value={when.phase}>
        {#each Object.entries(MOON_PHASES) as [value, label] (value)}
          <option {value}>{label}</option>
        {/each}
      </select>
    {/if}

    {#if onRemove}
      <button
        class="button icon-button color-delete"
        type="button"
        aria-label="Remove condition"
        onclick={onRemove}
      >
        <Delete />
      </button>
    {/if}
  </div>

  {#if when.type === "not"}
    <div class="nested">
      <WhenEditor bind:when={when.condition} />
    </div>
  {:else if when.type === "and" || when.type === "or"}
    {@const group = when}
    <div class="nested block-group">
      {#each group.conditions, i (i)}
        <WhenEditor
          bind:when={group.conditions[i]}
          onRemove={() => group.conditions.splice(i, 1)}
        />
      {/each}
      <div>
        <button
          class="button color-add"
          type="button"
          onclick={() => group.conditions.push(defaultCondition())}
        >
          <Add /><span>Add condition</span>
        </button>
      </div>
    </div>
  {/if}
</div>

<style>
  .when .inline-group {
    flex-wrap: wrap;
  }

  .when select {
    flex-grow: 0;
  }

  .nested {
    padding-inline-start: 0.75rem;
    border-inline-start: 2px solid lightgrey;
  }
</style>
