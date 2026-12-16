export const TIMES = {
  day: "Day",
  night: "Night",
};

export const PRECIPITATIONS = {
  any: "Raining or snowing anywhere",
  thunderstorm: "Thunderstorm",
  rain_at: "Raining on the flower",
  snow_at: "Snowing on the flower",
};

export const MOON_PHASES = {
  full_moon: "Full moon",
  waning_gibbous: "Waning gibbous",
  third_quarter: "Third quarter",
  waning_crescent: "Waning crescent",
  new_moon: "New moon",
  waxing_crescent: "Waxing crescent",
  first_quarter: "First quarter",
  waxing_gibbous: "Waxing gibbous",
};

export type When =
  | { type: "not"; condition: When }
  | { type: "or" | "and"; conditions: When[] }
  | { type: "day_night"; time: keyof typeof TIMES }
  | { type: "precipitation"; precipitation: keyof typeof PRECIPITATIONS }
  | { type: "moon_phase"; phase: keyof typeof MOON_PHASES };

export interface TransformBehavior {
  type: "transform";
  when: When;
  turns_into: string;
  particles?: { type: "trail"; particle_color: number };
  sounds?: { sound_event_long: string; sound_event_short: string };
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null;
}

function isKeyOf(options: object, value: unknown): boolean {
  return typeof value === "string" && Object.hasOwn(options, value);
}

function isWhen(value: unknown): value is When {
  if (!isObject(value)) {
    return false;
  }

  switch (value.type) {
    case "not":
      return isWhen(value.condition);
    case "or":
    case "and":
      return Array.isArray(value.conditions) && value.conditions.every(isWhen);
    case "day_night":
      return isKeyOf(TIMES, value.time);
    case "precipitation":
      return isKeyOf(PRECIPITATIONS, value.precipitation);
    case "moon_phase":
      return isKeyOf(MOON_PHASES, value.phase);
    default:
      return false;
  }
}

export function isTransformBehavior(value: unknown): value is TransformBehavior {
  if (!isObject(value) || value.type !== "transform") {
    return false;
  }

  const { when, turns_into, particles, sounds } = value;
  return (
    isWhen(when) &&
    typeof turns_into === "string" &&
    (particles === undefined ||
      (isObject(particles) &&
        particles.type === "trail" &&
        typeof particles.particle_color === "number")) &&
    (sounds === undefined ||
      (isObject(sounds) &&
        typeof sounds.sound_event_long === "string" &&
        typeof sounds.sound_event_short === "string"))
  );
}

export function isSturdyPlacementBehavior(value: unknown): boolean {
  return isObject(value) && value.type === "sturdy_placement";
}
