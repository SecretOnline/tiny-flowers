import { isTransformBehavior } from "./types/behaviors";
import type { CombinedFlowerData, FormState, ModMetadata } from "./types/state";

export type FlowerTab = "basics" | "appearance" | "gameplay" | "behaviors";

export interface Issue {
  tab: FlowerTab;
  message: string;
}

const IDENTIFIER_REGEX = /^[a-z0-9_.-]+:[a-z0-9_./-]+$/;
const MOD_ID_REGEX = /^[a-z][a-z0-9_-]{1,63}$/;

export function metadataIssues(metadata: ModMetadata): string[] {
  const issues: string[] = [];
  if (!metadata.id) {
    issues.push("Missing mod ID");
  } else if (!MOD_ID_REGEX.test(metadata.id)) {
    issues.push(
      "Invalid mod ID (2-64 characters: lowercase letters, numbers, _ and -, starting with a letter)",
    );
  }
  if (!metadata.version) {
    issues.push("Missing version");
  }
  if (!metadata.name) {
    issues.push("Missing mod name");
  }
  if (!metadata.icon) {
    issues.push("Missing mod icon");
  }
  return issues;
}

function flowerIssues(
  flower: CombinedFlowerData,
  idCounts: Map<string, number>,
): Issue[] {
  const issues: Issue[] = [];
  const add = (tab: FlowerTab, message: string) =>
    issues.push({ tab, message });

  if (!flower.id) {
    add("basics", "Missing ID");
  } else if (!IDENTIFIER_REGEX.test(flower.id)) {
    add("basics", "Invalid ID (expected namespace:path, in lowercase)");
  } else if ((idCounts.get(flower.id) ?? 0) > 1) {
    add("basics", "Another flower has the same ID");
  }

  if (!flower.originalId) {
    if (flower.id) {
      add("basics", "Missing Full Block ID");
    }
  } else if (flower.originalId !== flower.id) {
    if (!IDENTIFIER_REGEX.test(flower.originalId)) {
      add("basics", "Invalid Full Block ID (expected namespace:path, in lowercase)");
    }
  } else if (!flower.isSegmented && IDENTIFIER_REGEX.test(flower.id)) {
    add("basics", "Full Block ID is the same as the tiny flower's ID");
  }

  if (!flower.isSegmented) {
    if (!flower.name.some((n) => n.language === "en_us" && n.name.trim())) {
      add("basics", "No English (en_us) name");
    }
    if (flower.name.some((n) => n.name && !n.language)) {
      add("basics", "A translation is missing its language ID");
    }
    if (!flower.itemTexture) {
      add("appearance", "Missing item texture");
    }
  }

  const { parentModel } = flower;
  if (parentModel.type === "prefix") {
    if (!parentModel.prefix) {
      add("appearance", "No model selected");
    }
  } else if (
    !parentModel.model1 ||
    !parentModel.model2 ||
    !parentModel.model3 ||
    !parentModel.model4
  ) {
    add("appearance", "Custom parent models are incomplete");
  }

  for (const { slot, texture } of flower.blockTextures) {
    if (!slot) {
      add("appearance", "A texture mapping is missing its slot name");
    } else if (texture.type === "reference") {
      if (!texture.reference) {
        add("appearance", `Missing texture identifier for "${slot}"`);
      }
    } else if (texture.type !== "create" && !texture.file) {
      add("appearance", `Missing texture for "${slot}"`);
    }
  }

  if (flower.canSurviveOn.length === 0) {
    add("gameplay", "No blocks or tags this flower can survive on");
  } else if (flower.canSurviveOn.some((value) => !value)) {
    add("gameplay", "A \"can survive on\" entry is empty");
  }
  if (flower.suspiciousStewEffects.some((effect) => !effect.id)) {
    add("gameplay", "A suspicious stew effect is missing its ID");
  }

  for (const behavior of flower.behaviors) {
    if (!isTransformBehavior(behavior)) {
      continue;
    }
    if (!IDENTIFIER_REGEX.test(behavior.turns_into)) {
      add(
        "behaviors",
        behavior.turns_into
          ? `Invalid "turns into" ID: ${behavior.turns_into}`
          : "A transformation is missing what it turns into",
      );
    }
    if (
      behavior.sounds &&
      (!behavior.sounds.sound_event_long || !behavior.sounds.sound_event_short)
    ) {
      add("behaviors", "A transformation has sounds enabled but not filled in");
    }
  }

  return issues;
}

export function allFlowerIssues(state: FormState): Map<string, Issue[]> {
  const idCounts = new Map<string, number>();
  for (const { id } of state.flowers) {
    idCounts.set(id, (idCounts.get(id) ?? 0) + 1);
  }

  return new Map(
    state.flowers.map((flower) => [flower.key, flowerIssues(flower, idCounts)]),
  );
}
