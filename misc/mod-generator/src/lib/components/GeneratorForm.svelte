<script lang="ts">
  import { onMount } from "svelte";
  import { loadAutosave, writeAutosave } from "../autosave";
  import { dropzone } from "../dropzone";
  import { renderTemplateTexture } from "../flowerbedTemplates";
  import {
    addMissingFlowerbedStems,
    createFlower,
    flowerDisplayName,
  } from "../flowers";
  import {
    allFlowerIssues,
    metadataIssues,
    type FlowerTab,
  } from "../validation";
  import examplePackUrl from "../../assets/example_1.0.0.jar?url";
  import {
    convertFilesToForm,
    convertFilesToZip,
    convertFormToFiles,
    convertZipToFiles,
  } from "../conversion";
  import JSZip from "jszip";
  import { importOtherMod, isTinyFlowersPack } from "../importMod";
  import type { CombinedFlowerData, FormState } from "../types/state";
  import ImagePreview from "./ImagePreview.svelte";
  import FlowerSection from "./form/FlowerSection.svelte";
  import MetadataSection from "./form/MetadataSection.svelte";
  import Add from "./icons/Add.svelte";
  import Cube from "./icons/Cube.svelte";
  import Delete from "./icons/Delete.svelte";
  import Download from "./icons/Download.svelte";
  import Upload from "./icons/Upload.svelte";

  function createState(): FormState {
    return {
      stateVersion: 1,
      metadata: {
        id: "",
        version: "1.0.0",
        name: "",
        description: "",
        authors: [""],
        license: "MPL-2.0",
        icon: undefined,
      },
      flowers: [createFlower(false)],
    };
  }

  let formState: FormState = $state(createState());

  let logo = $state<File>();

  let selected = $state("mod");
  let tab = $state<FlowerTab>("basics");
  let showDetail = $state(false);
  let showProblems = $state(false);
  let resetCount = $state(0);

  let selectedIndex = $derived(
    formState.flowers.findIndex((flower) => flower.key === selected),
  );

  let modIssues = $derived(metadataIssues(formState.metadata));
  let flowerIssues = $derived(allFlowerIssues(formState));
  let problems = $derived([
    ...modIssues.map((message) => ({
      key: "mod",
      tab: undefined,
      label: "Mod details",
      message,
    })),
    ...formState.flowers.flatMap((flower) =>
      (flowerIssues.get(flower.key) ?? []).map((issue) => ({
        key: flower.key,
        tab: issue.tab,
        label: flowerDisplayName(flower),
        message: issue.message,
      })),
    ),
  ]);

  let isLoaded = $state(false);
  let saveFailed = $state(false);
  let unsaved: FormState | undefined;

  function flushAutosave() {
    if (!unsaved) {
      return;
    }
    const snapshot = unsaved;
    unsaved = undefined;
    writeAutosave(snapshot).then(
      () => {
        saveFailed = false;
      },
      (error) => {
        console.error("Autosave failed", error);
        saveFailed = true;
      },
    );
  }

  onMount(() => {
    loadAutosave()
      .then((saved) => {
        if (saved) {
          formState = addMissingFlowerbedStems(saved);
        }
      })
      .catch((error) => {
        console.error("Unable to load autosave", error);
        saveFailed = true;
      })
      .finally(() => {
        isLoaded = true;
      });
  });

  $effect(() => {
    if (!isLoaded) {
      return;
    }
    unsaved = $state.snapshot(formState) as FormState;
    const timeout = setTimeout(flushAutosave, 500);
    return () => clearTimeout(timeout);
  });

  function select(key: string, newTab?: FlowerTab) {
    selected = key;
    if (newTab) {
      tab = newTab;
    }
    showDetail = true;
    showProblems = false;
  }

  function addFlower(isSegmented: boolean) {
    const flower = createFlower(isSegmented);
    formState.flowers.push(flower);
    select(flower.key, "basics");
  }

  function removeFlower(key: string) {
    const index = formState.flowers.findIndex((f) => f.key === key);
    if (index < 0) {
      return;
    }
    formState.flowers.splice(index, 1);
    selected =
      formState.flowers[Math.min(index, formState.flowers.length - 1)]?.key ??
      "mod";
  }

  function startOver() {
    if (!confirm("This will clear the mod details and all flowers. Continue?")) {
      return;
    }
    formState = createState();
    logo = undefined;
    resetCount++;
    selected = "mod";
    tab = "basics";
    showDetail = false;
    showProblems = false;
  }

  function thumbnailFor(flower: CombinedFlowerData) {
    if (flower.itemTexture || flower.originalItemTexture) {
      return flower.itemTexture ?? flower.originalItemTexture;
    }
    for (const { texture } of flower.blockTextures) {
      if (texture.type !== "reference" && texture.file) {
        return texture.file;
      }
    }
    return undefined;
  }

  async function downloadJar() {
    const snapshot = $state.snapshot(formState) as FormState;

    try {
      await Promise.all(
        snapshot.flowers
          .flatMap((flower) => flower.blockTextures)
          .map(async ({ texture }) => {
            if (texture.type === "create") {
              texture.file = await renderTemplateTexture(
                texture.template,
                texture.colors,
              );
            }
          }),
      );
    } catch (error) {
      console.error("Unable to generate textures", error);
      alert("Some flower textures couldn't be generated, so the .jar wasn't downloaded.");
      return;
    }

    const files = convertFormToFiles(snapshot);
    const zip = await convertFilesToZip(files);

    const url = URL.createObjectURL(zip);

    const link = document.createElement("a");
    link.download = zip.name;
    link.href = url;

    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    URL.revokeObjectURL(url);
  }

  async function uploadJar(file: File) {
    if (
      ![
        "application/java-archive",
        "application/jar",
        "application/zip",
        "application/x-zip-compressed",
      ].includes(file.type)
    ) {
      return;
    }

    const asZip = new File([file], "input.zip", { type: "application/zip" });

    const zip = await JSZip.loadAsync(asZip);
    const imported = await importOtherMod(zip);

    if (!isTinyFlowersPack(zip)) {
      if (imported) {
        formState = imported.state;
        logo = imported.logo;
        selected = "mod";
        showDetail = false;
      }
      return;
    }

    const files = await convertZipToFiles(asZip);
    const newState = convertFilesToForm(files);

    const knownOriginalIds = new Set(newState.flowers.map((f) => f.originalId));
    const extraFlowers =
      imported?.state.flowers.filter((f) => !knownOriginalIds.has(f.originalId)) ??
      [];
    newState.flowers.push(...extraFlowers);
    newState.sourceStems = imported?.state.sourceStems;

    formState = addMissingFlowerbedStems(newState);
    selected = "mod";
    showDetail = false;
    logo = extraFlowers.length > 0 ? imported?.logo : undefined;
  }

  async function setToExamplePack() {
    const jar = await fetch(examplePackUrl)
      .then((response) => response.blob())
      .then(
        (blob) =>
          new File([blob], "example_1.0.0.jar", { type: "application/jar" }),
      );

    await uploadJar(jar);
  }
</script>

<svelte:window onpagehide={flushAutosave} />
<svelte:document onvisibilitychange={flushAutosave} />

{#if isLoaded}
  <div class="form-container">
    <h1>Tiny Flower Pack Generator</h1>
    <div class="block-group">
      <p>
        Create packs of tiny flowers for the <a
          href="https://modrinth.com/mod/tiny-flowers"
          target="_blank"
          rel="noopener noreferrer external">Tiny Flowers</a
        >
        mod. If you need even more customisation, check out the "For other mod developers"
        section of the
        <a
          href="https://github.com/SecretOnline/tiny-flowers"
          target="_blank"
          rel="noopener noreferrer">README on GitHub</a
        > for documentation on the JSON files the mod uses.
      </p>
      <p>
        All processing happens in your browser, no data is sent anywhere. Your
        progress is saved in this browser automatically. To keep a copy or move
        it elsewhere, download a .jar file and upload it again to restore.
      </p>
      {#if saveFailed}
        <p class="save-error" role="alert">
          Your progress couldn't be saved in this browser. Download a .jar file
          to avoid losing your work.
        </p>
      {/if}
      <div class="inline-group actions">
        <input
          type="file"
          class="visually-hidden"
          id="upload"
          accept=".jar,.zip"
          onchange={(event) => {
            const file = event.currentTarget.files?.[0];
            if (file) {
              uploadJar(file);
            }
            event.currentTarget.value = "";
          }}
        />
        <label
          use:dropzone
          class="file-input-facade button color-add upload-button"
          for="upload"
        >
          <Upload />
          <span>Upload .jar</span>
        </label>
        <button
          class="button color-add"
          type="button"
          onclick={() => downloadJar()}
        >
          <Download />
          <span>Download .jar</span>
        </button>
        {#if problems.length > 0}
          <button
            class="button problems-button"
            type="button"
            aria-expanded={showProblems}
            onclick={() => (showProblems = !showProblems)}
          >
            <span class="status-dot"></span>
            <span
              >{problems.length}
              {problems.length === 1 ? "problem" : "problems"}</span
            >
          </button>
        {/if}
        <button class="button" type="button" onclick={() => setToExamplePack()}>
          <Cube />
          <span>Load example pack</span>
        </button>
        <button class="button color-delete" type="button" onclick={startOver}>
          <Delete />
          <span>Start over</span>
        </button>
      </div>
      {#if showProblems && problems.length > 0}
        <ul class="issue-list problem-list">
          {#each problems as problem}
            <li>
              <button
                type="button"
                class="problem-link"
                onclick={() => select(problem.key, problem.tab)}
              >
                <strong>{problem.label}:</strong>
                {problem.message}
              </button>
            </li>
          {/each}
        </ul>
      {/if}
    </div>

    <h2>
      {formState.metadata.name || "New mod"} (v{formState.metadata.version ??
        "???"})
    </h2>

    <div class={["master-detail", showDetail && "show-detail"]}>
      <nav class="sidebar" aria-label="Mod contents">
        <button
          type="button"
          class={["nav-item", selectedIndex < 0 && "active"]}
          aria-current={selectedIndex < 0}
          onclick={() => select("mod")}
        >
          <ImagePreview file={formState.metadata.icon} alt="" />
          <span class="nav-label">Mod details</span>
          {#if modIssues.length > 0}
            <span
              class="status-dot"
              role="img"
              aria-label="Has problems"
              title={modIssues.join("\n")}
            ></span>
          {/if}
        </button>

        <h3>Flowers</h3>
        {#each formState.flowers as flower (flower.key)}
          {@const issues = flowerIssues.get(flower.key) ?? []}
          <button
            type="button"
            class={["nav-item", selected === flower.key && "active"]}
            aria-current={selected === flower.key}
            onclick={() => select(flower.key)}
          >
            <ImagePreview file={thumbnailFor(flower)} alt="" />
            <span class="nav-label">{flowerDisplayName(flower)}</span>
            {#if issues.length > 0}
              <span
                class="status-dot"
                role="img"
                aria-label="Has problems"
                title={issues.map((issue) => issue.message).join("\n")}
              ></span>
            {/if}
          </button>
        {/each}

        <button
          class="button color-add"
          type="button"
          onclick={() => addFlower(false)}
        >
          <Add /><span>Add new tiny flower</span>
        </button>
        <button
          class="button color-add"
          type="button"
          onclick={() => addFlower(true)}
        >
          <Add /><span>Add new segmented flower</span>
        </button>
      </nav>

      <div class="detail">
        <div class="back-button">
          <button
            class="button"
            type="button"
            onclick={() => (showDetail = false)}
          >
            Back to list
          </button>
        </div>

        <div hidden={selectedIndex >= 0}>
          {#key resetCount}
            <MetadataSection
              bind:metadata={formState.metadata}
              bind:logo
              flowers={formState.flowers}
            />
          {/key}
        </div>

        {#if selectedIndex >= 0}
          {#key formState.flowers[selectedIndex].key}
            <FlowerSection
              bind:flower={formState.flowers[selectedIndex]}
              bind:tab
              sourceStem={formState.sourceStems?.[
                formState.flowers[selectedIndex].originalId
              ]}
              issues={flowerIssues.get(selected) ?? []}
              onRemove={() => removeFlower(selected)}
            />
          {/key}
        {/if}
      </div>
    </div>
  </div>
{/if}

<style>
  .form-container {
    max-width: 1200px;
    margin: 0 auto;
    padding: 20px;
  }

  .actions {
    flex-wrap: wrap;
  }

  .upload-button {
    flex-grow: 0;
  }

  .save-error {
    color: #a23c3f;
    font-weight: 600;
  }

  .problems-button {
    --control-background-color: #fff7e6;
    --control-background-color-hover: #fdeec9;
    --control-border-color-light: #f0c36d;
    --control-border-color-dark: #c99a3f;
    color: black;
  }

  .problem-list {
    max-height: 16rem;
    overflow-y: auto;
  }

  .problem-link {
    padding: 0;
    background: none;
    border: none;
    text-align: start;
    color: inherit;
    text-decoration: underline;
  }

  .master-detail {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 1rem;
    margin-block-start: 1rem;
  }

  .sidebar {
    display: flex;
    flex-direction: column;
    gap: 0.5rem;
    align-content: start;
  }

  .sidebar h3 {
    margin-block-start: 0.5rem;
  }

  .nav-item {
    --preview-size: 32px;
    display: flex;
    align-items: center;
    gap: 0.5rem;
    padding: 0.25rem 0.5rem 0.25rem 0.25rem;
    background: #f5f5f5;
    border: 2px solid lightgrey;
    color: black;
    text-align: start;
  }
  .nav-item:hover {
    background: #e6e6e6;
  }
  .nav-item:focus-visible {
    outline: 2px solid #0060df;
  }
  .nav-item.active {
    border-color: var(--control-background-color);
    background: #e3f0fa;
  }

  .nav-label {
    flex-grow: 1;
    min-width: 0;
    overflow-wrap: anywhere;
    line-height: 1.2;
  }

  .detail {
    min-width: 0;
  }

  .detail :global(.metadata-section) {
    margin-block-start: 0;
  }

  @media (max-width: 799px) {
    .master-detail:not(.show-detail) .detail,
    .master-detail.show-detail .sidebar {
      display: none;
    }

    .back-button {
      margin-block-end: 0.5rem;
    }
  }

  @media (min-width: 800px) {
    .master-detail {
      grid-template-columns: 250px minmax(0, 1fr);
      align-items: start;
    }

    .sidebar {
      position: sticky;
      top: 0.5rem;
      max-height: calc(100vh - 1rem);
      overflow-y: auto;
    }

    .back-button {
      display: none;
    }
  }
</style>
