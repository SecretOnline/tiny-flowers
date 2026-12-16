<script lang="ts">
  import { getAbortSignal } from "svelte";
  import { extractSwatches } from "../../color";
  import { flowerDisplayName } from "../../flowers";
  import type { CombinedFlowerData } from "../../types/state";
  import { delay, identifierNamespace, identifierPath } from "../../util";
  import type { FlowerTab, Issue } from "../../validation";
  import Delete from "../icons/Delete.svelte";
  import BehaviorsEditor from "./BehaviorsEditor.svelte";
  import AppearanceTab from "./flower/AppearanceTab.svelte";
  import BasicsTab from "./flower/BasicsTab.svelte";
  import GameplayTab from "./flower/GameplayTab.svelte";

  const TABS: { id: FlowerTab; label: string }[] = [
    { id: "basics", label: "Basics" },
    { id: "appearance", label: "Appearance" },
    { id: "gameplay", label: "Gameplay" },
    { id: "behaviors", label: "Behaviors" },
  ];

  interface Props {
    flower: CombinedFlowerData;
    tab: FlowerTab;
    issues: Issue[];
    sourceStem: string | undefined;
    onRemove: () => void;
  }

  let {
    flower = $bindable(),
    tab = $bindable(),
    issues,
    sourceStem,
    onRemove,
  }: Props = $props();
  const uid = $props.id();

  let swatches = $state<string[]>([]);

  // svelte-ignore state_referenced_locally
  let didEditOriginalId = $state(
    flower.originalId !== "" && flower.originalId !== flower.id,
  );
  // svelte-ignore state_referenced_locally
  let didEditParentModelPrefix = $state(
    flower.parentModel.type === "prefix" &&
      flower.parentModel.prefix !== "" &&
      flower.parentModel.prefix !==
        `${identifierNamespace(flower.id)}:block/${identifierPath(flower.id)}`,
  );

  $effect(() => {
    const signal = getAbortSignal();
    if (!flower.originalItemTexture) {
      return;
    }
    const texture = $state.snapshot(flower.originalItemTexture);

    delay(100, signal).then(
      async () => {
        const loadingDelay = delay(150, signal);

        const rgbStrings = await extractSwatches(texture, 14);
        loadingDelay.then(
          () => {
            if (!signal.aborted) {
              swatches = Array.from(rgbStrings);
            }
          },
          () => {},
        );
      },
      () => {},
    );
  });
</script>

<section class="flower input-group">
  <div class="inline-group">
    <h3>{flowerDisplayName(flower)}</h3>
    <button
      class="button icon-button color-delete"
      type="button"
      aria-label="Delete flower"
      onclick={onRemove}
    >
      <Delete />
    </button>
  </div>

  <div class="tabs" role="tablist">
    {#each TABS as { id, label } (id)}
      {@const count = issues.filter((issue) => issue.tab === id).length}
      <button
        type="button"
        role="tab"
        class={["tab", tab === id && "active"]}
        id="tab-{uid}-{id}"
        aria-selected={tab === id}
        aria-controls="panel-{uid}-{id}"
        onclick={() => (tab = id)}
      >
        {label}
        {#if count > 0}
          <span
            class="status-dot"
            role="img"
            aria-label="{count} {count === 1 ? 'problem' : 'problems'}"
          ></span>
        {/if}
      </button>
    {/each}
  </div>

  {#each TABS as { id } (id)}
    {@const tabIssues = issues.filter((issue) => issue.tab === id)}
    <div
      role="tabpanel"
      id="panel-{uid}-{id}"
      aria-labelledby="tab-{uid}-{id}"
      hidden={tab !== id}
    >
      <div class="panel">
        {#if tabIssues.length > 0}
          <ul class="issue-list">
            {#each tabIssues as issue}
              <li>{issue.message}</li>
            {/each}
          </ul>
        {/if}

        {#if id === "basics"}
          <BasicsTab
            bind:flower
            bind:didEditOriginalId
            {didEditParentModelPrefix}
          />
        {:else if id === "appearance"}
          <AppearanceTab
            bind:flower
            bind:didEditParentModelPrefix
            {swatches}
            {sourceStem}
          />
        {:else if id === "gameplay"}
          <GameplayTab bind:flower />
        {:else}
          <BehaviorsEditor bind:behaviors={flower.behaviors} {swatches} />
        {/if}
      </div>
    </div>
  {/each}
</section>

<style>
  .flower {
    display: flex;
    flex-direction: column;
    gap: 1rem;
    container-type: inline-size;
  }

  h3 {
    flex-grow: 1;
    min-width: 0;
    overflow-wrap: anywhere;
  }

  .tabs {
    display: flex;
    flex-wrap: wrap;
    border-block-end: 2px solid lightgrey;
  }

  .tab {
    display: inline-flex;
    align-items: center;
    gap: 0.4rem;
    padding: 0.35rem 0.75rem;
    background: transparent;
    border: none;
    border-block-end: 3px solid transparent;
    color: #414141;
  }
  .tab:hover {
    background: #e6e6e6;
  }
  .tab:focus-visible {
    outline: 2px solid #0060df;
    outline-offset: -2px;
  }
  .tab.active {
    color: black;
    font-weight: 600;
    border-block-end-color: var(--control-background-color);
  }

  .panel {
    display: flex;
    flex-direction: column;
    gap: 1rem;
  }
</style>
