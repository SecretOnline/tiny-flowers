import JSZip from "jszip";
import type { CombinedFlowerData, FormState } from "./types/state";
import { identifierNamespace, identifierPath } from "./util";

const TINY_FLOWERS_DATA_REGEX = /^data\/[^/]+\/tiny_flowers\/tiny_flower\/.+\.json$/;
const EXCLUDED_NAMESPACES = new Set(["minecraft", "c", "neoforge", "forge"]);
const TALL_BLOCKSTATE_REGEX = /half=(lower|upper)|"half"\s*:|doubleblockhalf/i;
const SEGMENTED_BLOCKSTATE_REGEX = /flower_amount|segment_amount/i;
const SAPLING_BLOCKSTATE_REGEX = /stage=/i;
const TALL_NAME_REGEX = /(^tall_|_tall$)/;

export interface ImportedMod {
  state: FormState;
  logo: File | undefined;
}

export function isTinyFlowersPack(zip: JSZip): boolean {
  return Object.keys(zip.files).some((name) =>
    TINY_FLOWERS_DATA_REGEX.test(name),
  );
}

interface ModInfo {
  id: string | undefined;
  name: string | undefined;
  logoFile: string | undefined;
  iconFile: string | undefined;
}

async function readText(zip: JSZip, path: string): Promise<string | undefined> {
  return zip.file(path)?.async("text");
}

async function readJson<T>(zip: JSZip, path: string): Promise<T | undefined> {
  const text = await readText(zip, path);
  if (text === undefined) {
    return undefined;
  }

  try {
    return JSON.parse(text) as T;
  } catch {
    return undefined;
  }
}

async function readModInfo(zip: JSZip): Promise<ModInfo> {
  const info: ModInfo = {
    id: undefined,
    name: undefined,
    logoFile: undefined,
    iconFile: undefined,
  };

  const fabric = await readJson<{
    id?: string;
    name?: string;
    icon?: string | Record<string, string>;
  }>(zip, "fabric.mod.json");
  if (fabric) {
    info.id = fabric.id;
    info.name = fabric.name;
    if (typeof fabric.icon === "string") {
      info.iconFile = fabric.icon;
    } else if (fabric.icon) {
      const sizes = Object.keys(fabric.icon).sort((a, b) => +b - +a);
      info.iconFile = sizes.length > 0 ? fabric.icon[sizes[0]] : undefined;
    }
  }

  const toml =
    (await readText(zip, "META-INF/neoforge.mods.toml")) ??
    (await readText(zip, "META-INF/mods.toml"));
  if (toml) {
    const modsSection = toml.split(/^\s*\[\[mods\]\]/m)[1] ?? "";
    const read = (key: string) =>
      modsSection.match(new RegExp(`^\\s*${key}\\s*=\\s*["']([^"'\\n]+)["']`, "m"))?.[1];

    info.id ??= read("modId");
    info.name ??= read("displayName");
    info.logoFile = read("logoFile");
  }

  return info;
}

async function findLogo(
  zip: JSZip,
  info: ModInfo,
  namespace: string,
): Promise<File | undefined> {
  const names = Object.keys(zip.files);
  const rootLogos = names.filter(
    (name) => !name.includes("/") && /logo.*\.png$/i.test(name),
  );

  const candidates = [
    info.iconFile,
    info.logoFile,
    ...rootLogos,
    `assets/${namespace}/textures/gui/logo.png`,
  ];

  for (const candidate of candidates) {
    if (!candidate) {
      continue;
    }

    const entry = zip.file(candidate.replace(/^\/+/, ""));
    if (entry) {
      const blob = await entry.async("blob");
      return new File([blob], "logo.png", { type: "image/png" });
    }
  }

  return undefined;
}

type TagKind = "item" | "block";
interface TagFile {
  values?: (string | { id: string })[];
}

async function resolveTag(
  zip: JSZip,
  kind: TagKind,
  tagId: string,
  visited = new Set<string>(),
): Promise<string[]> {
  const key = `${kind}/${tagId}`;
  if (visited.has(key)) {
    return [];
  }
  visited.add(key);

  const namespace = identifierNamespace(tagId);
  const path = identifierPath(tagId);
  const tag =
    (await readJson<TagFile>(zip, `data/${namespace}/tags/${kind}/${path}.json`)) ??
    (await readJson<TagFile>(zip, `data/${namespace}/tags/${kind}s/${path}.json`));

  const result: string[] = [];
  for (const value of tag?.values ?? []) {
    const entry = typeof value === "string" ? value : value.id;
    if (entry.startsWith("#")) {
      result.push(...(await resolveTag(zip, kind, entry.slice(1), visited)));
    } else {
      result.push(entry.includes(":") ? entry : `minecraft:${entry}`);
    }
  }

  return result;
}

async function resolveBothKinds(zip: JSZip, tagId: string): Promise<string[]> {
  const [items, blocks] = await Promise.all([
    resolveTag(zip, "item", tagId),
    resolveTag(zip, "block", tagId),
  ]);

  return [...items, ...blocks];
}

function collectModelIds(value: unknown, result: string[] = []): string[] {
  if (typeof value !== "object" || value === null) {
    return result;
  }
  for (const [key, child] of Object.entries(value)) {
    if (key === "model" && typeof child === "string") {
      result.push(child);
    } else {
      collectModelIds(child, result);
    }
  }
  return result;
}

type ModelTexture = string | { sprite?: string };

async function resolveModelStem(
  zip: JSZip,
  rawModelId: string,
): Promise<string | undefined> {
  const textures: Record<string, ModelTexture> = {};
  const visited = new Set<string>();
  let next: string | undefined = rawModelId;
  while (next) {
    const modelId: string = next.includes(":") ? next : `minecraft:${next}`;
    if (visited.has(modelId)) {
      break;
    }
    visited.add(modelId);

    const model: { parent?: string; textures?: Record<string, ModelTexture> } | undefined =
      await readJson(
        zip,
        `assets/${identifierNamespace(modelId)}/models/${identifierPath(modelId)}.json`,
      );
    for (const [slot, texture] of Object.entries(model?.textures ?? {})) {
      textures[slot] ??= texture;
    }
    next = model?.parent;
  }

  const seenSlots = new Set<string>();
  let slot = "stem";
  while (!seenSlots.has(slot)) {
    seenSlots.add(slot);
    const texture = textures[slot];
    const value = typeof texture === "string" ? texture : texture?.sprite;
    if (!value) {
      return undefined;
    }
    if (!value.startsWith("#")) {
      return value.includes(":") ? value : `minecraft:${value}`;
    }
    slot = value.slice(1);
  }
  return undefined;
}

async function findSourceStems(zip: JSZip): Promise<Record<string, string>> {
  const stems: Record<string, string> = {};
  for (const name of Object.keys(zip.files)) {
    const match = name.match(/^assets\/([^/]+)\/blockstates\/(.+)\.json$/);
    if (!match || EXCLUDED_NAMESPACES.has(match[1])) {
      continue;
    }

    const modelIds = new Set(collectModelIds(await readJson(zip, name)));
    for (const modelId of modelIds) {
      const stem = await resolveModelStem(zip, modelId);
      if (stem) {
        stems[`${match[1]}:${match[2]}`] = stem;
        break;
      }
    }
  }
  return stems;
}

function titleCase(path: string): string {
  return path
    .split(/[_/]/)
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
    .join(" ");
}

async function findOriginalItemTexture(
  zip: JSZip,
  id: string,
): Promise<File | undefined> {
  const namespace = identifierNamespace(id);
  const path = identifierPath(id);

  async function textureFromId(rawId: string) {
    const textureId = rawId.includes(":") ? rawId : `minecraft:${rawId}`;
    const texturePath = identifierPath(textureId);
    const entry = zip.file(
      `assets/${identifierNamespace(textureId)}/textures/${texturePath}.png`,
    );
    if (!entry) {
      return undefined;
    }
    const blob = await entry.async("blob");
    return new File([blob], `${texturePath.split("/").pop()}.png`, {
      type: "image/png",
    });
  }

  let modelId = `${namespace}:item/${path}`;
  const itemDefinition = await readJson<{ model?: { model?: string } }>(
    zip,
    `assets/${namespace}/items/${path}.json`,
  );
  if (itemDefinition?.model?.model) {
    modelId = itemDefinition.model.model;
  }

  const model = await readJson<{ textures?: Record<string, string> }>(
    zip,
    `assets/${identifierNamespace(modelId)}/models/${identifierPath(modelId)}.json`,
  );
  const layer0 = model?.textures?.layer0;
  if (layer0) {
    const fromModel = await textureFromId(layer0);
    if (fromModel) {
      return fromModel;
    }
  }

  return (
    (await textureFromId(`${namespace}:item/${path}`)) ??
    (await textureFromId(`${namespace}:block/${path}`))
  );
}

export async function importOtherMod(
  zip: JSZip,
): Promise<ImportedMod | undefined> {
  const info = await readModInfo(zip);

  const [smallFlowers, beeFood, leaves, tallFlowers, cTallFlowers] =
    await Promise.all([
      resolveBothKinds(zip, "minecraft:small_flowers"),
      resolveBothKinds(zip, "minecraft:bee_food"),
      resolveBothKinds(zip, "minecraft:leaves"),
      resolveBothKinds(zip, "minecraft:tall_flowers"),
      resolveBothKinds(zip, "c:flowers/tall"),
    ]);

  const leavesSet = new Set(leaves);
  const tallSet = new Set([...tallFlowers, ...cTallFlowers]);

  const candidates = [
    ...smallFlowers,
    ...beeFood.filter((id) => !leavesSet.has(id)),
  ].filter(
    (id, index, all) =>
      all.indexOf(id) === index &&
      !EXCLUDED_NAMESPACES.has(identifierNamespace(id)) &&
      !tallSet.has(id) &&
      !identifierPath(id).endsWith("leaves") &&
      !identifierPath(id).endsWith("sapling") &&
      !TALL_NAME_REGEX.test(identifierPath(id)),
  );

  const namespaceCounts = new Map<string, number>();
  const accepted: { id: string; canBePotted: boolean }[] = [];
  for (const id of candidates) {
    const namespace = identifierNamespace(id);
    const path = identifierPath(id);

    const blockstate = await readText(
      zip,
      `assets/${namespace}/blockstates/${path}.json`,
    );
    if (
      blockstate === undefined ||
      TALL_BLOCKSTATE_REGEX.test(blockstate) ||
      SEGMENTED_BLOCKSTATE_REGEX.test(blockstate) ||
      SAPLING_BLOCKSTATE_REGEX.test(blockstate)
    ) {
      continue;
    }

    namespaceCounts.set(namespace, (namespaceCounts.get(namespace) ?? 0) + 1);
    accepted.push({
      id,
      canBePotted:
        zip.file(`assets/${namespace}/blockstates/potted_${path}.json`) !== null,
    });
  }

  const primaryNamespace =
    info.id ??
    [...namespaceCounts.entries()].sort((a, b) => b[1] - a[1])[0]?.[0] ??
    "";

  const langByNamespace = new Map<string, Record<string, string>>();
  async function getLang(namespace: string) {
    if (!langByNamespace.has(namespace)) {
      langByNamespace.set(
        namespace,
        (await readJson<Record<string, string>>(
          zip,
          `assets/${namespace}/lang/en_us.json`,
        )) ?? {},
      );
    }
    return langByNamespace.get(namespace)!;
  }

  const flowers: CombinedFlowerData[] = [];
  for (const { id, canBePotted } of accepted) {
    const namespace = identifierNamespace(id);
    const path = identifierPath(id);
    const lang = await getLang(namespace);
    const originalName =
      lang[`block.${namespace}.${path}`] ??
      lang[`item.${namespace}.${path}`] ??
      titleCase(path);

    flowers.push({
      key: crypto.randomUUID(),
      id: `${namespace}:tiny_${path}`,
      name: [{ language: "en_us", name: `Tiny ${originalName}` }],
      originalId: id,
      isSegmented: false,
      canBePotted,
      canSurviveOn: ["#tiny_flowers:supports_vegetation"],
      suspiciousStewEffects: [],
      itemTexture: undefined,
      originalItemTexture: await findOriginalItemTexture(zip, id),
      parentModel: { type: "prefix", prefix: "tiny_flowers:block/garden" },
      blockTextures: [
        {
          slot: "flowerbed",
          texture: {
            type: "create",
            template: "tiny_flowers",
            colors: [],
            file: undefined,
          },
        },
      ],
      behaviors: [],
    });
  }

  const displayName = info.name ?? titleCase(primaryNamespace);

  return {
    state: {
      stateVersion: 1,
      metadata: {
        id: primaryNamespace ? `tiny_${primaryNamespace}` : "",
        version: "1.0.0",
        name: `Tiny Flowers for ${displayName}`,
        description: `Adds Tiny Flowers support to the ${displayName} mod.`,
        authors: [""],
        license: "MPL-2.0",
        icon: undefined,
      },
      flowers,
      sourceStems: await findSourceStems(zip),
    },
    logo: await findLogo(zip, info, primaryNamespace),
  };
}
