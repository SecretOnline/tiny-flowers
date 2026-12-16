<script lang="ts">
  import { dropzone } from "../../dropzone";
  import { getAbortSignal } from "svelte";
  import { extractSwatches } from "../../color";
  import type { CombinedFlowerData, TextureFile } from "../../types/state";
  import {
    delay,
    identifierNamespace,
    identifierPath,
    pottedParentForPrefix,
  } from "../../util";
  import Add from "../icons/Add.svelte";
  import Brush from "../icons/Brush.svelte";
  import Close from "../icons/Close.svelte";
  import Delete from "../icons/Delete.svelte";
  import ExpandDown from "../icons/ExpandDown.svelte";
  import ExpandRight from "../icons/ExpandRight.svelte";
  import Image from "../icons/Image.svelte";
  import ImageUpload from "../icons/ImageUpload.svelte";
  import ImagePreview from "../ImagePreview.svelte";
  import BehaviorsEditor from "./BehaviorsEditor.svelte";
  import BlockTextureRow from "./BlockTextureRow.svelte";
  import IconTextureEditor from "./IconTextureEditor.svelte";
  import Check from "../icons/Check.svelte";
  import Empty from "../icons/Empty.svelte";

  const PREDEFINED_BLOCK_MODELS = [
    {
      value: "petals",
      name: "Pink Petals",
      id: "minecraft:block/flowerbed",
      slots: ["flowerbed"],
    },
    {
      value: "leaf_litter",
      name: "Leaf Litter",
      id: "tiny_flowers:block/garden_leaf_litter",
      slots: ["flowerbed"],
    },
    {
      value: "garden",
      name: "1 layer (default stem)",
      id: "tiny_flowers:block/garden",
      slots: ["flowerbed"],
    },
    {
      value: "garden_untinted",
      name: "1 layer (custom stem)",
      id: "tiny_flowers:block/garden_untinted",
      slots: ["flowerbed", "stem"],
    },
    {
      value: "garden_double",
      name: "2 layers (default stem)",
      id: "tiny_flowers:block/garden_double",
      slots: ["flowerbed", "flowerbed_upper"],
    },
    {
      value: "garden_double_untinted",
      name: "2 layers (custom stem)",
      id: "tiny_flowers:block/garden_double_untinted",
      slots: ["flowerbed", "flowerbed_upper", "stem"],
    },
    {
      value: "garden_triple",
      name: "3 layers (default stem)",
      id: "tiny_flowers:block/garden_triple",
      slots: ["flowerbed", "flowerbed_middle", "flowerbed_upper"],
    },
    {
      value: "garden_triple_untinted",
      name: "3 layers (custom stem)",
      id: "tiny_flowers:block/garden_triple_untinted",
      slots: ["flowerbed", "flowerbed_middle", "flowerbed_upper", "stem"],
    },
  ];

  interface Props {
    flower: CombinedFlowerData;
    onRemove?: () => void;
  }

  let { flower = $bindable(), onRemove }: Props = $props();
  const uid = $props.id();

  let swatches = $state<string[]>([]);
  let isEditorOpen = $state(false);

  function getGeneratedParentModelPrefix(id: string) {
    return `${identifierNamespace(id)}:block/${identifierPath(id)}`;
  }

  let didEditOriginalId = $state(
    flower.originalId !== "" && flower.originalId !== flower.id,
  );
  let didEditParentModelPrefix = $state(
    flower.parentModel.type === "prefix" &&
      flower.parentModel.prefix !== "" &&
      flower.parentModel.prefix !== getGeneratedParentModelPrefix(flower.id),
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

  function addFlowerName() {
    flower.name.push({ language: "", name: "" });
  }

  function removeFlowerName(index: number) {
    flower.name.splice(index, 1);
  }

  function addSurvivalBlock(value = "") {
    flower.canSurviveOn.push(value);
  }

  function removeSurvivalBlock(index: number) {
    flower.canSurviveOn.splice(index, 1);
  }

  function addEffect() {
    flower.suspiciousStewEffects.push({
      id: "",
      duration: 0,
    });
  }

  function removeEffect(index: number) {
    flower.suspiciousStewEffects.splice(index, 1);
  }

  function addBlockTexture() {
    flower.blockTextures.push({
      slot: "",
      texture: flower.isSegmented
        ? { type: "reference", reference: "" }
        : { type: "file", file: undefined },
    });
  }

  function removeBlockTexture(index: number) {
    flower.blockTextures.splice(index, 1);
  }

  let flowerName = $derived(
    flower.name.find((lang) => lang.language === "en_us")?.name ||
      flower.id ||
      (flower.isSegmented ? "New segmented flower" : "New flower"),
  );

  let hasFileTexture = $derived(
    flower.blockTextures.some(
      (entry) => entry.texture.type === "file" || entry.texture.type === "edit",
    ),
  );
  let hasCreateTexture = $derived(
    flower.blockTextures.some((entry) => entry.texture.type === "create"),
  );
</script>

{#if flower.isExpanded}
  <section class="flower-data-section layout-grid input-group">
    <div class="inline-group flower-data-expand">
      <button
        type="button"
        class="button icon-button"
        onclick={() => {
          flower.isExpanded = false;
        }}
      >
        <ExpandDown />
      </button>
      <h4 class="expand-heading">
        {flowerName}
      </h4>
      {#if onRemove}
        <button
          class="button icon-button color-delete"
          type="button"
          onclick={onRemove}
        >
          <Delete />
        </button>
      {/if}
    </div>

    <div class="block-group flower-data-id">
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
                flower.parentModel.prefix =
                  getGeneratedParentModelPrefix(value);
              }
            }
          }
          placeholder="your_mod_id:tiny_flower_id"
        />
      </div>
    </div>

    <div class="block-group flower-data-potted">
      <label for="can-be-potted-{uid}">Flower Pot?</label>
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
      </div>
      <p>
        Whether this flower type should be able to be placed in a Flower Pot.
      </p>
    </div>

    <div class="block-group flower-data-original">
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
        When Florists' Shears are used on this block, it will be turned into
        Tiny Flowers.
      </p>
    </div>

    {#if !flower.isSegmented}
      <div class="block-group flower-data-original-item-texture">
        <label for="original-texture-{uid}"
          >(Optional) Original Item Texture</label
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
          <label use:dropzone
            class="file-input-facade button"
            for={`original-texture-${uid}`}
          >
            {#if flower.originalItemTexture?.name}
              <Image /><span>{flower.originalItemTexture.name}</span>
            {:else}
              <ImageUpload /><span>Browse...</span>
            {/if}
          </label>
        </div>

        <label class="image-preview-label" for="original-texture-{uid}">
          <ImagePreview
            file={flower.originalItemTexture}
            alt={flower.name.find((e) => e.language === "en_us")?.name ??
              flower.id}
          />
        </label>

        <p>
          Upload the original item texture here to get color palette suggestions
          in texture editors. This file is optional, and is not exported when
          downloading.
        </p>
      </div>
    {/if}

    {#if !flower.isSegmented}
      <div class="block-group flower-data-item">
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
          <label use:dropzone class="file-input-facade button" for={`item-texture-${uid}`}>
            {#if flower.itemTexture?.name}
              <Image /><span>{flower.itemTexture.name}</span>
            {:else}
              <ImageUpload /><span>Browse...</span>
            {/if}
          </label>
        </div>

        {#if isEditorOpen}
          <button
            type="button"
            class="button"
            onclick={() => (isEditorOpen = false)}
          >
            <Close /><span>Close editor</span>
          </button>
        {:else}
          <button
            type="button"
            class="button"
            onclick={() => (isEditorOpen = true)}
          >
            <Brush /><span>Edit</span>
          </button>
        {/if}

        <label class="image-preview-label" for="item-texture-{uid}">
          <ImagePreview
            file={flower.itemTexture}
            alt={flower.name.find((e) => e.language === "en_us")?.name ??
              flower.id}
          />
        </label>
      </div>
    {/if}

    {#if isEditorOpen}
      <div class="block-group flower-data-texture-editor">
        <IconTextureEditor
          original={flower.originalItemTexture}
          bind:value={flower.itemTexture}
          {swatches}
        />
      </div>
    {/if}

    {#if !flower.isSegmented}
      <div class="block-group flower-data-translations input-group">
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
              <tr class="name-item">
                <td>
                  <label
                    class="visually-hidden"
                    for={`${flower.id}_lang_id_${entry.language}`}
                    >Language ID</label
                  >
                  <div class="inline-group">
                    <input
                      type="text"
                      class="text-input"
                      id={`${flower.id}_lang_id_${entry.language}`}
                      bind:value={flower.name[i].language}
                    />
                  </div>
                </td>
                <td>
                  <label
                    class="visually-hidden"
                    for={`${flower.id}_lang_name_${entry.language}`}
                    >Flower Name</label
                  >
                  <div class="inline-group">
                    <input
                      type="text"
                      class="text-input"
                      id={`${flower.id}_lang_name_${entry.language}`}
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
                    onclick={() => removeFlowerName(i)}
                  >
                    <Delete />
                  </button>
                </td>
              </tr>
            {/each}
          </tbody>
        </table>

        <button
          class="button color-add"
          type="button"
          onclick={() => addFlowerName()}
        >
          <Add /><span>Add translation</span>
        </button>
      </div>
    {/if}

    <div class="block-group flower-data-survive input-group">
      <h4 class="input-group-heading">Can Survive On</h4>
      <ul class="input-list">
        {#each flower.canSurviveOn, i (i)}
          <li class="input-list-item inline-group">
            <input
              type="text"
              class="text-input"
              bind:value={flower.canSurviveOn[i]}
            />
            <button
              class="button icon-button color-delete"
              type="button"
              onclick={() => removeSurvivalBlock(i)}
            >
              <Delete />
            </button>
          </li>
        {/each}
      </ul>

      <div class="inline-group">
        <button
          class="button color-add"
          type="button"
          onclick={() => addSurvivalBlock()}
        >
          <Add /><span>Add block or tag</span>
        </button>

        <button
          class="button color-add"
          type="button"
          onclick={() => addSurvivalBlock("#tiny_flowers:supports_vegetation")}
        >
          <Add /><span>Add default tag</span>
        </button>
      </div>
    </div>

    <div class="block-group flower-data-effects input-group">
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
            <tr class="effect-item">
              <td>
                <label
                  class="visually-hidden"
                  for={`${flower.id}_effect_id_${i}`}>Effect ID</label
                >
                <div class="inline-group">
                  <input
                    type="text"
                    class="text-input"
                    id={`${flower.id}_effect_id_${i}`}
                    bind:value={effect.id}
                    placeholder="minecraft:effect_id"
                  />
                </div>
              </td>
              <td>
                <label
                  class="visually-hidden"
                  for={`${flower.id}_effect_duration_${i}`}
                  >Duration (ticks)</label
                >
                <div class="inline-group">
                  <input
                    type="number"
                    class="text-input"
                    id={`${flower.id}_effect_duration_${i}`}
                    bind:value={effect.duration}
                  />
                </div>
              </td>
              <td>
                <button
                  class="button icon-button color-delete"
                  type="button"
                  onclick={() => removeEffect(i)}
                >
                  <Delete />
                </button>
              </td>
            </tr>
          {/each}
        </tbody>
      </table>

      <button
        class="button color-add"
        type="button"
        onclick={() => addEffect()}
      >
        <Add /><span>Add effect</span>
      </button>
    </div>

    <div class="block-group flower-data-behaviors input-group">
      <h4 class="input-group-heading">Behaviors</h4>
      <BehaviorsEditor bind:behaviors={flower.behaviors} {swatches} />
    </div>

    <div class="block-group flower-data-parent-preset">
      <label for="model-parent-preset-{uid}">Model Parent Preset</label>
      <p>
        The Tiny Flowers mod provides a set of built-in models that only need
        the upwards facing textures defined. In general, try to use the fewest
        number of layers while still getting the idea of the original flower
        across.
      </p>
      <p>
        The "Pink Petals" model has only a single stem in positions 2 and 4. The
        layered models added by Tiny Flowers have three stems in position 2, and
        two stems in position 4 for added variety.
      </p>
      <div class="preset-button-grid">
        {#each PREDEFINED_BLOCK_MODELS as model}
          <button
            type="button"
            class="button"
            value={model.value}
            onclick={() => {
              flower.parentModel = { type: "prefix", prefix: model.id };
              flower.blockTextures = model.slots.map(
                (slot) =>
                  flower.blockTextures.find((t) => t.slot === slot) ?? {
                    slot,
                    texture: flower.isSegmented
                      ? { type: "reference", reference: "" }
                      : { type: "file", file: undefined },
                  },
              );
            }}>{model.name}</button
          >
        {/each}
      </div>
    </div>

    <div class="block-group flower-data-parent">
      <label for="model-parent-base-{uid}">Parent Models</label>
      <div class="inline-group">
        <select
          class="button"
          id="parent-model-type-{uid}"
          bind:value={
            () => flower.parentModel.type,
            (value) => {
              if (value === "prefix") {
                if (flower.parentModel.type === "custom") {
                  // Try set parent prefix based on first model
                  const modelMatch =
                    flower.parentModel.model1.match(/^(.*)_1$/);
                  if (modelMatch) {
                    flower.parentModel = {
                      type: "prefix",
                      prefix: modelMatch[1],
                    };

                    // If the parent prefix is the same as the generated ID, keep it in sync with the id input.
                    if (
                      flower.isSegmented &&
                      modelMatch[1] === getGeneratedParentModelPrefix(flower.id)
                    ) {
                      didEditParentModelPrefix = false;
                    }
                  } else {
                    flower.parentModel = {
                      type: "prefix",
                      prefix: getGeneratedParentModelPrefix(flower.id),
                    };
                  }
                } else {
                  flower.parentModel = {
                    type: "prefix",
                    prefix: getGeneratedParentModelPrefix(flower.id),
                  };
                }
              } else if (value === "custom") {
                if (
                  flower.parentModel.type === "prefix" &&
                  flower.parentModel.prefix !== ""
                ) {
                  flower.parentModel = {
                    type: "custom",
                    model1: `${flower.parentModel.prefix}_1`,
                    model2: `${flower.parentModel.prefix}_2`,
                    model3: `${flower.parentModel.prefix}_3`,
                    model4: `${flower.parentModel.prefix}_4`,
                    modelPotted: flower.canBePotted
                      ? pottedParentForPrefix(flower.parentModel.prefix)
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
            }
          }
        >
          <option value="prefix">Prefix</option>
          <option value="custom">Custom</option>
        </select>
      </div>
      {#if flower.parentModel.type === "prefix"}
        {@const prefix = flower.parentModel.prefix ?? "<prefix>"}
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="parent-model-prefix-{uid}"
            placeholder="namespace:block/identifier"
            bind:value={
              () =>
                flower.parentModel.type === "prefix"
                  ? flower.parentModel.prefix
                  : "",
              (value) => {
                // Type guards needed to make Typescript happy, this branch is only possible when the type is `prefix`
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
            <code>{prefix}_4</code>, and <code>{pottedParentForPrefix(prefix)}</code>.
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
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="parent-model-1-{uid}"
            placeholder="namespace:block/identifier_1"
            bind:value={flower.parentModel.model1}
          />
        </div>
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="parent-model-2-{uid}"
            placeholder="namespace:block/identifier_2"
            bind:value={flower.parentModel.model2}
          />
        </div>
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="parent-model-3-{uid}"
            placeholder="namespace:block/identifier_3"
            bind:value={flower.parentModel.model3}
          />
        </div>
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="parent-model-4-{uid}"
            placeholder="namespace:block/identifier_4"
            bind:value={flower.parentModel.model4}
          />
        </div>
        <div class="inline-group">
          <input
            type="text"
            class="text-input"
            id="parent-model-potted-{uid}"
            placeholder="namespace:block/identifier_potted"
            bind:value={flower.parentModel.modelPotted}
          />
        </div>
      {/if}
    </div>

    <div class="block-group flower-data-block input-group">
      <h4 class="input-group-heading">Block Textures</h4>

      <table class="input-table">
        <thead>
          <tr>
            <th>Texture Slot</th>
            <th>Type</th>
            {#if hasCreateTexture}
              <th> Template </th>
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
            <th>Identifier</th>
            <th class="delete-column"></th>
            {#if hasFileTexture || hasCreateTexture}
              <th>Preview</th>
            {/if}
          </tr>
        </thead>
        <tbody>
          {#each flower.blockTextures, i (i)}
            <BlockTextureRow
              bind:entry={flower.blockTextures[i]}
              {hasFileTexture}
              {hasCreateTexture}
              blockId={flower.id}
              {swatches}
              original={flower.originalItemTexture}
              onRemove={() => removeBlockTexture(i)}
            />
          {/each}
        </tbody>
      </table>

      <button
        class="button color-add"
        type="button"
        onclick={() => addBlockTexture()}
      >
        <Add /><span>Add texture mapping</span>
      </button>
    </div>
  </section>
{:else}
  {@const previewTexture =
    flower.itemTexture ??
    (
      flower.blockTextures.find(
        (t) =>
          t.slot === "particle" &&
          (t.texture.type === "file" || t.texture.type === "edit"),
      )?.texture as TextureFile
    )?.file ??
    undefined}
  <section class="flower-data-section-collapsed input-group inline-group">
    <button
      type="button"
      class="button icon-button expand-align-top"
      onclick={() => {
        flower.isExpanded = true;
      }}
    >
      <ExpandRight />
    </button>
    <h4 class="expand-heading expand-align-top">
      {flowerName}
    </h4>
    {#if flower.isSegmented}
      <span>(Segmented)</span>
    {:else}
      {#if flower.originalItemTexture}
        <ImagePreview
          file={flower.originalItemTexture}
          alt={`Original ${flowerName}`}
        />
        <span>→</span>
      {/if}
      <ImagePreview file={previewTexture} alt={flowerName} />
    {/if}
    <button
      class="button icon-button color-delete expand-align-top"
      type="button"
      onclick={onRemove}
    >
      <Delete />
    </button>
  </section>
{/if}

<style>
  .flower-data-section-collapsed {
    display: flex;
  }

  .expand-heading {
    flex-grow: 1;
  }

  .expand-align-top {
    align-self: flex-start;
    align-self: start;
  }

  .flower-data-section {
    grid-template-areas:
      "expand" "id" "original" "potted" "segmented" "original-texture" "item" "texture-editor" "translations"
      "survive" "effects" "behaviors" "parent-preset" "parent" "tint" "block";
  }

  .flower-data-expand {
    grid-area: expand;
  }
  .flower-data-id {
    grid-area: id;
  }
  .flower-data-translations {
    grid-area: translations;
  }
  .flower-data-potted {
    grid-area: potted;
  }
  .flower-data-original {
    grid-area: original;
  }
  .flower-data-original-item-texture {
    grid-area: original-texture;
  }
  .flower-data-texture-editor {
    grid-area: texture-editor;
  }
  .flower-data-survive {
    grid-area: survive;
  }
  .flower-data-item {
    grid-area: item;
  }
  .flower-data-effects {
    grid-area: effects;
  }
  .flower-data-behaviors {
    grid-area: behaviors;
  }
  .flower-data-parent {
    grid-area: parent;
  }
  .flower-data-parent-preset {
    grid-area: parent-preset;
  }
  .flower-data-block {
    grid-area: block;
  }

  @media (min-width: 560px) {
    .flower-data-section {
      grid-template-columns: repeat(2, minmax(0, 1fr));
      grid-template-areas:
        "expand expand"
        "id id"
        "original original"
        "potted potted"
        "original-texture item"
        "texture-editor texture-editor"
        "translations translations"
        "survive survive"
        "effects effects"
        "behaviors behaviors"
        "parent-preset parent-preset"
        "parent tint"
        "block block";
    }
  }

  @media (min-width: 1072px) {
    .flower-data-section {
      grid-template-columns: repeat(4, minmax(0, 1fr));
      grid-template-areas:
        "expand expand expand expand"
        "id id id potted"
        "original original original-texture item"
        "texture-editor texture-editor texture-editor texture-editor"
        "translations translations translations translations"
        "survive survive effects effects"
        "behaviors behaviors behaviors behaviors"
        "parent-preset parent-preset parent parent"
        "block block block block";
    }
  }

  .input-table {
    width: 100%;
    overflow-x: auto;
  }

  .preset-button-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 0.5rem;
  }

  .delete-column {
    width: 28px;
  }
</style>
