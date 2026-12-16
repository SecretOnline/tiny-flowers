import type { AllFiles, TinyFlowerDataJson } from "./types/files";

type Version = `${number}.${number}.${number}`;

interface Requirement {
  since: Version;
  test: (flower: TinyFlowerDataJson) => boolean;
}

const BASE_VERSION: Version = "2.0.0";

// Only list features that break the mod on older versions, not ones that are merely missing there.
const requirements: Requirement[] = [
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

export function minimumVersion(data: AllFiles["data"]): Version {
  let minimum = BASE_VERSION;
  for (const flower of Object.values(data.tinyFlowers)) {
    if (!flower) {
      continue;
    }

    for (const { since, test } of requirements) {
      if (isNewer(since, minimum) && test(flower)) {
        minimum = since;
      }
    }
  }

  return minimum;
}
