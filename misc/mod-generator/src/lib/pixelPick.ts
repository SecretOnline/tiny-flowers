export interface PickedPixel {
  hex: string;
  transparent: boolean;
}

export function pixelToPick(
  canvas: HTMLCanvasElement,
  x: number,
  y: number,
): PickedPixel | undefined {
  if (x < 0 || y < 0 || x >= canvas.width || y >= canvas.height) {
    return undefined;
  }
  const ctx = canvas.getContext("2d");
  if (!ctx) {
    return undefined;
  }
  const [r, g, b, a] = ctx.getImageData(x, y, 1, 1).data;
  const hex = `#${[r, g, b]
    .map((v) => v.toString(16).padStart(2, "0"))
    .join("")}`.toUpperCase();
  return { hex, transparent: a === 0 };
}
