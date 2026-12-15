<script lang="ts">
  import { dropzone } from "../dropzone";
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
  import FlowerSection from "./form/FlowerSection.svelte";
  import MetadataSection from "./form/MetadataSection.svelte";
  import Add from "./icons/Add.svelte";
  import Cube from "./icons/Cube.svelte";
  import Download from "./icons/Download.svelte";
  import Upload from "./icons/Upload.svelte";

  let formState: FormState = $state({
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
    flowers: [
      {
        id: "",
        name: [{ language: "en_us", name: "" }],
        originalId: "",
        isSegmented: false,
        canBePotted: true,
        canSurviveOn: ["#tiny_flowers:supports_vegetation"],
        suspiciousStewEffects: [],
        itemTexture: undefined,
        parentModel: { type: "prefix", prefix: "" },
        blockTextures: [],
        isExpanded: true,
        behaviors: [],
      },
    ],
  });

  let logo = $state<File>();

  function removeFlower(index: number) {
    formState.flowers.splice(index, 1);
  }

  async function downloadJar() {
    const snapshot = $state.snapshot(formState);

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

    formState = newState;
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
      All processing happens in your browser, no data is sent anywhere. If you
      need to save your progress, just download a .jar file and upload it again
      to restore.
    </p>
    <div class="inline-group">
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
        }}
      />
      <label use:dropzone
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
      <button class="button" type="button" onclick={() => setToExamplePack()}>
        <Cube />
        <span>Load example pack</span>
      </button>
    </div>
  </div>

  <h2>
    {formState.metadata.name || "New mod"} (v{formState.metadata.version ??
      "???"})
  </h2>

  <MetadataSection bind:metadata={formState.metadata} bind:logo />

  <section class="flowers-section">
    <div class="inline-group">
      <h3>Flowers</h3>
    </div>

    {#each formState.flowers, flowerIndex (flowerIndex)}
      <FlowerSection
        bind:flower={formState.flowers[flowerIndex]}
        onRemove={() => removeFlower(flowerIndex)}
      />
    {/each}

    <div class="inline-group">
      <button
        class="button color-add"
        type="button"
        onclick={() =>
          formState.flowers.push({
            id: "",
            name: [{ language: "en_us", name: "" }],
            originalId: "",
            isSegmented: false,
            canBePotted: true,
            canSurviveOn: ["#tiny_flowers:supports_vegetation"],
            suspiciousStewEffects: [],
            itemTexture: undefined,
            parentModel: { type: "prefix", prefix: "" },
            blockTextures: [],
            isExpanded: true,
            behaviors: [],
          })}
      >
        <Add /><span>Add new tiny flower</span>
      </button>
      <button
        class="button color-add"
        type="button"
        onclick={() =>
          formState.flowers.push({
            id: "",
            name: [],
            originalId: "",
            isSegmented: true,
            canBePotted: true,
            canSurviveOn: ["#tiny_flowers:supports_vegetation"],
            suspiciousStewEffects: [],
            itemTexture: undefined,
            parentModel: { type: "prefix", prefix: "" },
            blockTextures: [],
            isExpanded: true,
            behaviors: [],
          })}
      >
        <Add /><span>Add new segmented flower</span>
      </button>
    </div>
  </section>
</div>

<style>
  .form-container {
    max-width: 1200px;
    margin: 0 auto;
    padding: 20px;
  }

  .flowers-section {
    display: flex;
    flex-direction: column;
    gap: 1rem;
    margin-block-start: 1.5rem;
  }

  .upload-button {
    flex-grow: 0;
  }
</style>
