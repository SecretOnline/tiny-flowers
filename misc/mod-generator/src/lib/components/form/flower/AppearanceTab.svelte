<script lang="ts">
  import { dropzone } from "../../../dropzone";
  import {
    applyPreset,
    findPreset,
    flowerDisplayName,
    MODEL_PRESETS,
    needsAdvancedModelOptions,
    type ModelPreset,
  } from "../../../flowers";
  import type {
    BlockTextureEntry,
    CombinedFlowerData,
  } from "../../../types/state";
  import {
    identifierNamespace,
    identifierPath,
    pottedParentForPrefix,
  } from "../../../util";
  import ImagePreview from "../../ImagePreview.svelte";
  import Add from "../../icons/Add.svelte";
  import Brush from "../../icons/Brush.svelte";
  import Close from "../../icons/Close.svelte";
  import Image from "../../icons/Image.svelte";
  import ImageUpload from "../../icons/ImageUpload.svelte";
  import BlockTextureRow from "../BlockTextureRow.svelte";
  import IconTextureEditor from "../IconTextureEditor.svelte";
  import ModelThumbnail from "./ModelThumbnail.svelte";

  interface Props {
    flower: CombinedFlowerData;
    swatches: string[];
    didEditParentModelPrefix: boolean;
    sourceStem: string | undefined;
  }

  let {
    flower = $bindable(),
    swatches,
    didEditParentModelPrefix = $bindable(),
    sourceStem,
  }: Props = $props();
  const uid = $props.id();

  const STEMS = [
    { id: "default", label: "Default" },
    { id: "custom", label: "Custom" },
  ] as const;
  type Stem = (typeof STEMS)[number]["id"];

  const layeredPresets = MODEL_PRESETS.filter((p) => p.group === "layered");
  const vanillaPresets = MODEL_PRESETS.filter((p) => p.group === "vanilla");
  const stashedTextures = new Map<string, BlockTextureEntry>();

  let isEditorOpen = $state(false);
  // svelte-ignore state_referenced_locally
  let showAdvanced = $state(needsAdvancedModelOptions(flower));

  let selectedPreset = $derived(showAdvanced ? undefined : findPreset(flower));
  // svelte-ignore state_referenced_locally
  let stem = $state<Stem>(findPreset(flower)?.stem === "custom" ? "custom" : "default");
  let displayName = $derived(flowerDisplayName(flower));

  let hasFileTexture = $derived(
    flower.blockTextures.some(
      (entry) => entry.texture.type === "file" || entry.texture.type === "edit",
    ),
  );
  let hasCreateTexture = $derived(
    flower.blockTextures.some((entry) => entry.texture.type === "create"),
  );
  let showIdentifier = $derived(
    showAdvanced ||
      flower.blockTextures.some((entry) => entry.texture.type === "reference"),
  );

  function getGeneratedParentModelPrefix(id: string) {
    return `${identifierNamespace(id)}:block/${identifierPath(id)}`;
  }

  function selectPreset(preset: ModelPreset) {
    showAdvanced = false;
    applyPreset(flower, preset, stashedTextures, sourceStem);
  }

  function selectLayers(layers: number, newStem: Stem) {
    stem = newStem;
    selectPreset(
      layeredPresets.find((p) => p.layers === layers && p.stem === newStem)!,
    );
  }

  function addBlockTexture() {
    flower.blockTextures.push({
      slot: "",
      texture: flower.isSegmented
        ? { type: "reference", reference: "" }
        : { type: "file", file: undefined },
    });
  }

  function setParentModelType(value: CombinedFlowerData["parentModel"]["type"]) {
    if (value === "prefix") {
      const modelMatch =
        flower.parentModel.type === "custom"
          ? flower.parentModel.model1.match(/^(.*)_1$/)
          : null;
      const generated = getGeneratedParentModelPrefix(flower.id);
      flower.parentModel = {
        type: "prefix",
        prefix: modelMatch ? modelMatch[1] : generated,
      };
      if (flower.isSegmented && modelMatch?.[1] === generated) {
        didEditParentModelPrefix = false;
      }
    } else if (
      flower.parentModel.type === "prefix" &&
      flower.parentModel.prefix !== ""
    ) {
      const { prefix } = flower.parentModel;
      flower.parentModel = {
        type: "custom",
        model1: `${prefix}_1`,
        model2: `${prefix}_2`,
        model3: `${prefix}_3`,
        model4: `${prefix}_4`,
        modelPotted: flower.canBePotted
          ? pottedParentForPrefix(prefix)
          : undefined,
      };
    } else {
      flower.parentModel = {
        type: "custom",
        model1: "",
        model2: "",
        model3: "",
        model4: "",
        modelPotted: "",
      };
    }
  }
</script>

{#if !flower.isSegmented}
  <div class="item-textures">
    <div class="block-group">
      <label for="item-texture-{uid}">Item Texture</label>
      <div class="inline-group">
        <input
          type="file"
          class="visually-hidden"
          id="item-texture-{uid}"
          accept="image/png"
          bind:files={
            () => {
              const dt = new DataTransfer();
              if (flower.itemTexture) {
                dt.items.add(flower.itemTexture);
              }
              return dt.files;
            },
            (newFiles) => {
              flower.itemTexture = newFiles?.[0] ?? undefined;
            }
          }
        />
        <label
          use:dropzone
          class="file-input-facade button"
          for="item-texture-{uid}"
        >
          {#if flower.itemTexture?.name}
            <Image /><span>{flower.itemTexture.name}</span>
          {:else}
            <ImageUpload /><span>Browse...</span>
          {/if}
        </label>
      </div>

      <button
        type="button"
        class="button"
        onclick={() => (isEditorOpen = !isEditorOpen)}
      >
        {#if isEditorOpen}
          <Close /><span>Close editor</span>
        {:else}
          <Brush /><span>Edit</span>
        {/if}
      </button>

      <label class="image-preview-label" for="item-texture-{uid}">
        <ImagePreview file={flower.itemTexture} alt={displayName} />
      </label>
    </div>

    <div class="block-group">
      <label for="original-texture-{uid}">(Optional) Original Item Texture</label
      >
      <div class="inline-group">
        <input
          type="file"
          class="visually-hidden"
          id="original-texture-{uid}"
          accept="image/png"
          bind:files={
            () => {
              const dt = new DataTransfer();
              if (flower.originalItemTexture) {
                dt.items.add(flower.originalItemTexture);
              }
              return dt.files;
            },
            (newFiles) => {
              flower.originalItemTexture = newFiles?.[0] ?? undefined;
            }
          }
        />
        <label
          use:dropzone
          class="file-input-facade button"
          for="original-texture-{uid}"
        >
          {#if flower.originalItemTexture?.name}
            <Image /><span>{flower.originalItemTexture.name}</span>
          {:else}
            <ImageUpload /><span>Browse...</span>
          {/if}
        </label>
      </div>

      <label class="image-preview-label" for="original-texture-{uid}">
        <ImagePreview file={flower.originalItemTexture} alt={displayName} />
      </label>

      <p>
        Upload the original item texture here to get color palette suggestions
        in texture editors. This file is optional, and is not exported when
        downloading.
      </p>
    </div>
  </div>

  {#if isEditorOpen}
    <IconTextureEditor
      original={flower.originalItemTexture}
      bind:value={flower.itemTexture}
      {swatches}
    />
  {/if}
{/if}

<div class="block-group">
  <h4 class="input-group-heading">Model</h4>
  <p>
    Pick the model that best matches your flower. In general, try to use the
    fewest number of layers while still getting the idea of the original flower
    across.
  </p>
  <p>
    The "Pink Petals" model has only a single stem in positions 2 and 4. The
    layered models added by Tiny Flowers have three stems in position 2, and two
    stems in position 4 for added variety.
  </p>
  <h5>Tiny Flowers</h5>
  <span class="option-label">Layers</span>
  <div class="preset-grid layers" role="group" aria-label="Layers">
    {#each layeredPresets.filter((p) => p.stem === stem) as preset (preset.layers)}
      {@const selected = selectedPreset?.id === preset.id}
      <button
        type="button"
        class={["preset", selected && "selected"]}
        aria-pressed={selected}
        onclick={() => selectLayers(preset.layers, stem)}
      >
        <ModelThumbnail {preset} />
        <span>{preset.layers} {preset.layers === 1 ? "layer" : "layers"}</span>
      </button>
    {/each}
  </div>
  {#if selectedPreset?.group === "layered"}
    {@const layers = selectedPreset.layers}
    <span class="option-label">Stem</span>
    <div class="preset-grid stems" role="group" aria-label="Stem">
      {#each STEMS as option (option.id)}
        <button
          type="button"
          class={["preset", stem === option.id && "selected"]}
          aria-pressed={stem === option.id}
          onclick={() => selectLayers(layers, option.id)}
        >
          {option.label}
        </button>
      {/each}
    </div>
  {/if}

  <h5>Vanilla</h5>
  <div class="preset-grid">
    {#each vanillaPresets as preset (preset.id)}
      {@const selected = selectedPreset?.id === preset.id}
      <button
        type="button"
        class={["preset", selected && "selected"]}
        aria-pressed={selected}
        onclick={() => selectPreset(preset)}
      >
        <ModelThumbnail {preset} />
        <span>{preset.name}</span>
      </button>
    {/each}
  </div>

  <h5>Advanced</h5>
  <div class="preset-grid">
    <button
      type="button"
      class={["preset", showAdvanced && "selected"]}
      aria-pressed={showAdvanced}
      onclick={() => (showAdvanced = true)}
    >
      <span>Custom model</span>
    </button>
  </div>
</div>

{#if showAdvanced}
  <div class="block-group input-group">
    <label for="parent-model-type-{uid}">Parent Models</label>
    <div class="inline-group">
      <select
        class="button"
        id="parent-model-type-{uid}"
        bind:value={() => flower.parentModel.type, setParentModelType}
      >
        <option value="prefix">Prefix</option>
        <option value="custom">Custom</option>
      </select>
    </div>
    {#if flower.parentModel.type === "prefix"}
      {@const prefix = flower.parentModel.prefix || "<prefix>"}
      <div class="inline-group">
        <input
          type="text"
          class="text-input"
          aria-label="Parent model prefix"
          placeholder="namespace:block/identifier"
          bind:value={
            () =>
              flower.parentModel.type === "prefix"
                ? flower.parentModel.prefix
                : "",
            (value) => {
              if (flower.parentModel.type === "prefix") {
                flower.parentModel.prefix = value;
              }
              didEditParentModelPrefix = true;
            }
          }
        />
      </div>
      {#if flower.canBePotted}
        <p>
          This generator will generate 5 block models, with parents of <code
            >{prefix}_1</code
          >, <code>{prefix}_2</code>, <code>{prefix}_3</code>,
          <code>{prefix}_4</code>, and
          <code>{pottedParentForPrefix(prefix)}</code>.
        </p>
      {:else}
        <p>
          This generator will generate 4 block models, with parents of <code
            >{prefix}_1</code
          >, <code>{prefix}_2</code>, <code>{prefix}_3</code>, and
          <code>{prefix}_4</code>.
        </p>
      {/if}
    {:else if flower.parentModel.type === "custom"}
      {#each [1, 2, 3, 4] as const as n (n)}
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            aria-label="Parent model {n}"
            placeholder="namespace:block/identifier_{n}"
            bind:value={flower.parentModel[`model${n}`]}
          />
        </div>
      {/each}
      <div class="inline-group">
        <input
          type="text"
          class="text-input"
          aria-label="Potted parent model"
          placeholder="namespace:block/identifier_potted"
          bind:value={flower.parentModel.modelPotted}
        />
      </div>
    {/if}
  </div>
{/if}

{#if flower.blockTextures.length > 0 || showAdvanced}
  <div class="block-group input-group">
    <h4 class="input-group-heading">Block Textures</h4>

    <div class="table-scroll">
      <table class="input-table">
        <thead>
          <tr>
            <th>Texture Slot</th>
            <th>Type</th>
            {#if hasCreateTexture}
              <th>Template</th>
            {/if}
            {#if hasFileTexture || hasCreateTexture}
              <th>
                {#if hasFileTexture}
                  File
                {/if}
                {#if hasFileTexture && hasCreateTexture}
                  /
                {/if}
                {#if hasCreateTexture}
                  Colors
                {/if}
              </th>
            {/if}
            {#if showIdentifier}
              <th>Identifier</th>
            {/if}
            {#if showAdvanced}
              <th class="delete-column"></th>
            {/if}
            {#if hasFileTexture || hasCreateTexture}
              <th>Preview</th>
            {/if}
          </tr>
        </thead>
        <tbody>
          {#each flower.blockTextures as entry, i (entry)}
            <BlockTextureRow
              bind:entry={flower.blockTextures[i]}
              {hasFileTexture}
              {hasCreateTexture}
              {showIdentifier}
              advanced={showAdvanced}
              blockId={flower.id}
              {swatches}
              original={flower.originalItemTexture}
              onRemove={() => flower.blockTextures.splice(i, 1)}
            />
          {/each}
        </tbody>
      </table>
    </div>

    {#if showAdvanced}
      <div>
        <button
          class="button color-add"
          type="button"
          onclick={() => addBlockTexture()}
        >
          <Add /><span>Add texture mapping</span>
        </button>
      </div>
    {/if}
  </div>
{/if}

<style>
  .item-textures {
    display: grid;
    gap: 1rem;
  }

  @container (min-width: 520px) {
    .item-textures {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  h5 {
    margin: 0.5rem 0 0;
    font-size: inherit;
    font-weight: 600;
  }

  .preset-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(min(9rem, 100%), 1fr));
    gap: 0.5rem;
  }

  .preset-grid.layers {
    grid-template-columns: repeat(3, minmax(0, 9rem));
  }

  .preset-grid.stems {
    grid-template-columns: repeat(2, minmax(0, 9rem));
  }

  .option-label {
    font-size: 0.875em;
    color: #414141;
  }

  .preset {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 0.25rem;
    padding: 0.5rem;
    background: #fafafa;
    border: 2px solid lightgrey;
    color: black;
    line-height: 1.2;
  }
  .preset:hover {
    background: #e6e6e6;
  }
  .preset:focus-visible {
    outline: 2px solid #0060df;
  }
  .preset.selected {
    border-color: var(--control-background-color);
    background: #e3f0fa;
  }

  .table-scroll {
    overflow-x: auto;
  }

  .input-table {
    width: 100%;
  }

  .delete-column {
    width: 28px;
  }
</style>
