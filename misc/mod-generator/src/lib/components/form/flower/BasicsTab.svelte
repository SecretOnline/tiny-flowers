<script lang="ts">
  import type { CombinedFlowerData } from "../../../types/state";
  import { identifierNamespace, identifierPath } from "../../../util";
  import Add from "../../icons/Add.svelte";
  import Delete from "../../icons/Delete.svelte";
  import Edit from "../../icons/Edit.svelte";

  interface Props {
    flower: CombinedFlowerData;
    didEditOriginalId: boolean;
    didEditParentModelPrefix: boolean;
  }

  let {
    flower = $bindable(),
    didEditOriginalId = $bindable(),
    didEditParentModelPrefix,
  }: Props = $props();
  const uid = $props.id();

  // svelte-ignore state_referenced_locally
  let showOriginalId = $state(flower.originalId !== flower.id);
</script>

<div class="block-group">
  <label for="flower-id-{uid}">ID</label>
  <div class="inline-group">
    <input
      type="text"
      class="text-input"
      id="flower-id-{uid}"
      bind:value={
        () => flower.id,
        (value) => {
          flower.id = value;

          if (!didEditOriginalId) {
            flower.originalId = value;
          }
          if (
            flower.isSegmented &&
            !didEditParentModelPrefix &&
            flower.parentModel.type === "prefix"
          ) {
            flower.parentModel.prefix = `${identifierNamespace(value)}:block/${identifierPath(value)}`;
          }
        }
      }
      placeholder="your_mod_id:tiny_flower_id"
    />
  </div>
</div>

<div class="block-group">
  {#if showOriginalId}
    <label for="original-id-{uid}">Full Block ID</label>
    <div class="inline-group">
      <input
        type="text"
        class="text-input"
        id="original-id-{uid}"
        bind:value={
          () => flower.originalId,
          (value) => {
            flower.originalId = value;
            didEditOriginalId = true;
          }
        }
        placeholder="your_mod_id:flower_id"
      />
    </div>
    <p>
      When Florists' Shears are used on this block, it will be turned into Tiny
      Flowers.
    </p>
  {:else}
    <p>
      When Florists' Shears are used on the block with the same ID as above, it
      will be turned into Tiny Flowers.
    </p>
    <div>
      <button
        type="button"
        class="button"
        onclick={() => (showOriginalId = true)}
      >
        <Edit /><span>Use a different block ID</span>
      </button>
    </div>
  {/if}
</div>

{#if !flower.isSegmented}
  <div class="block-group input-group">
    <h4 class="input-group-heading">Translations</h4>

    <table class="input-table">
      <thead>
        <tr>
          <th>Language ID</th>
          <th>Flower Name</th>
          <th class="delete-column"></th>
        </tr>
      </thead>
      <tbody>
        {#each flower.name as entry, i (i)}
          <tr>
            <td>
              <label class="visually-hidden" for="lang-id-{uid}-{i}"
                >Language ID</label
              >
              <div class="inline-group">
                <input
                  type="text"
                  class="text-input"
                  id="lang-id-{uid}-{i}"
                  bind:value={flower.name[i].language}
                />
              </div>
            </td>
            <td>
              <label class="visually-hidden" for="lang-name-{uid}-{i}"
                >Flower Name</label
              >
              <div class="inline-group">
                <input
                  type="text"
                  class="text-input"
                  id="lang-name-{uid}-{i}"
                  bind:value={flower.name[i].name}
                  placeholder={entry.language.startsWith("en_")
                    ? "Tiny ..."
                    : undefined}
                />
              </div>
            </td>
            <td>
              <button
                class="button icon-button color-delete"
                type="button"
                aria-label="Remove translation"
                onclick={() => flower.name.splice(i, 1)}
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
        onclick={() => flower.name.push({ language: "", name: "" })}
      >
        <Add /><span>Add translation</span>
      </button>
    </div>
  </div>
{/if}

<style>
  .input-table {
    width: 100%;
  }

  .delete-column {
    width: 28px;
  }
</style>
