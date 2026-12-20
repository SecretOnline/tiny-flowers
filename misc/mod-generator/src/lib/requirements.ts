import type {
  AllFiles,
  BlockModelGeneratedJson,
  TinyFlowerDataJson,
} from "./types/files";

type Version = `${number}.${number}.${number}`;

interface Requirement<T> {
  since: Version;
  test: (value: T) => boolean;
}

const BASE_VERSION: Version = "2.0.0";

// Only list features that break the mod on older versions, not ones that are merely missing there.
const flowerRequirements: Requirement<TinyFlowerDataJson>[] = [
  {
    since: "2.1.0",
    test: (flower) =>
      flower.can_survive_on?.includes("#tiny_flowers:supports_vegetation") ??
      false,
  },
  {
    since: "2.2.0",
    test: (flower) => hasBehavior(flower, "transform"),
  },
];

const blockModelRequirements: Requirement<BlockModelGeneratedJson>[] = [
  {
    since: "2.2.0",
    test: (model) =>
      /^tiny_flowers:block\/(garden_low_([1-4]|potted)|garden_leaf_litter_untinted_[1-4])$/.test(
        model.parent,
      ),
  },
];

function hasBehavior(flower: TinyFlowerDataJson, type: string): boolean {
  return (
    flower.behaviors?.some(
      (behavior) => (behavior as { type?: unknown } | null)?.type === type,
    ) ?? false
  );
}

function isNewer(a: Version, b: Version): boolean {
  return a.localeCompare(b, undefined, { numeric: true }) > 0;
}

function applyRequirements<T>(
  minimum: Version,
  values: (T | undefined)[],
  requirements: Requirement<T>[],
): Version {
  for (const value of values) {
    if (!value) {
      continue;
    }

    for (const { since, test } of requirements) {
      if (isNewer(since, minimum) && test(value)) {
        minimum = since;
      }
    }
  }

  return minimum;
}

export function minimumVersion(files: AllFiles): Version {
  let minimum = BASE_VERSION;
  minimum = applyRequirements(
    minimum,
    Object.values(files.data.tinyFlowers),
    flowerRequirements,
  );
  minimum = applyRequirements(
    minimum,
    Object.values(files.assets.models.block),
    blockModelRequirements,
  );
  return minimum;
}
