import type { BlockTextureEntry, CombinedFlowerData } from "./types/state";

export const MODEL_PRESETS = [
  {
    name: "Pink Petals",
    id: "minecraft:block/flowerbed",
    slots: ["flowerbed"],
    layers: 1,
    stem: "single",
    group: "vanilla",
  },
  {
    name: "Leaf Litter",
    id: "tiny_flowers:block/garden_leaf_litter",
    slots: ["flowerbed"],
    layers: 1,
    stem: "none",
    group: "vanilla",
  },
  {
    name: "1 layer (default stem)",
    id: "tiny_flowers:block/garden",
    slots: ["flowerbed"],
    layers: 1,
    stem: "default",
    group: "layered",
  },
  {
    name: "1 layer (custom stem)",
    id: "tiny_flowers:block/garden_untinted",
    slots: ["flowerbed", "stem"],
    layers: 1,
    stem: "custom",
    group: "layered",
  },
  {
    name: "2 layers (default stem)",
    id: "tiny_flowers:block/garden_double",
    slots: ["flowerbed", "flowerbed_upper"],
    layers: 2,
    stem: "default",
    group: "layered",
  },
  {
    name: "2 layers (custom stem)",
    id: "tiny_flowers:block/garden_double_untinted",
    slots: ["flowerbed", "flowerbed_upper", "stem"],
    layers: 2,
    stem: "custom",
    group: "layered",
  },
  {
    name: "3 layers (default stem)",
    id: "tiny_flowers:block/garden_triple",
    slots: ["flowerbed", "flowerbed_middle", "flowerbed_upper"],
    layers: 3,
    stem: "default",
    group: "layered",
  },
  {
    name: "3 layers (custom stem)",
    id: "tiny_flowers:block/garden_triple_untinted",
    slots: ["flowerbed", "flowerbed_middle", "flowerbed_upper", "stem"],
    layers: 3,
    stem: "custom",
    group: "layered",
  },
] as const;

export type ModelPreset = (typeof MODEL_PRESETS)[number];

export function findPreset(flower: CombinedFlowerData) {
  const { parentModel } = flower;
  if (parentModel.type !== "prefix") {
    return undefined;
  }
  return MODEL_PRESETS.find((preset) => preset.id === parentModel.prefix);
}

export function needsAdvancedModelOptions(flower: CombinedFlowerData) {
  const preset = findPreset(flower);
  if (!preset) {
    return (
      flower.parentModel.type === "custom" ||
      flower.parentModel.prefix !== "" ||
      flower.blockTextures.length > 0
    );
  }

  const slots: readonly string[] = preset.slots;
  return (
    flower.blockTextures.length !== slots.length ||
    !slots.every((slot) => flower.blockTextures.some((t) => t.slot === slot))
  );
}

export function applyPreset(
  flower: CombinedFlowerData,
  preset: ModelPreset,
  stash: Map<string, BlockTextureEntry>,
) {
  const slots: readonly string[] = preset.slots;
  for (const entry of flower.blockTextures) {
    if (!slots.includes(entry.slot)) {
      stash.set(entry.slot, entry);
    }
  }

  flower.parentModel = { type: "prefix", prefix: preset.id };
  flower.blockTextures = slots.map((slot) => {
    const entry = flower.blockTextures.find((t) => t.slot === slot) ??
      stash.get(slot) ?? {
        slot,
        texture: flower.isSegmented
          ? { type: "reference", reference: "" }
          : { type: "file", file: undefined },
      };
    stash.delete(slot);
    return entry;
  });
}

export function createFlower(isSegmented: boolean): CombinedFlowerData {
  return {
    key: crypto.randomUUID(),
    id: "",
    name: isSegmented ? [] : [{ language: "en_us", name: "" }],
    originalId: "",
    isSegmented,
    canBePotted: true,
    canSurviveOn: ["#tiny_flowers:supports_vegetation"],
    suspiciousStewEffects: [],
    itemTexture: undefined,
    parentModel: { type: "prefix", prefix: "" },
    blockTextures: [],
    behaviors: [],
  };
}

export function flowerDisplayName(flower: CombinedFlowerData) {
  return (
    flower.name.find((lang) => lang.language === "en_us")?.name ||
    flower.id ||
    (flower.isSegmented ? "New segmented flower" : "New flower")
  );
}
