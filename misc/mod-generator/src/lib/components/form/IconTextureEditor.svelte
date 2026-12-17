<script lang="ts">
  import ColorPicker from "svelte-awesome-color-picker";
  import Colorize from "../icons/Colorize.svelte";
  import Edit from "../icons/Edit.svelte";
  import InkEraser from "../icons/InkEraser.svelte";
  import Select from "../icons/Select.svelte";
  import MoveSelection from "../icons/MoveSelection.svelte";
  import DragPan from "../icons/DragPan.svelte";
  import OriginalPicker from "./OriginalPicker.svelte";
  import { pixelToPick, type PickedPixel } from "../../pixelPick";
  import { getAbortSignal } from "svelte";

  interface Props {
    original?: File;
    value?: File;
    swatches?: string[];
  }

  const CANVAS_RESOLUTION = 16;

  const PIXEL_COUNT = CANVAS_RESOLUTION * CANVAS_RESOLUTION;
  const IS_MAC = /mac/i.test(navigator.platform);
  const SELECT_TITLE = IS_MAC
    ? "Rectangle select (Cmd to add, Option to subtract)"
    : "Rectangle select (Ctrl to add, Alt to subtract)";

  type Tool =
    | "pencil"
    | "eraser"
    | "eyedropper"
    | "select"
    | "moveSelection"
    | "movePixels";

  type Point = { x: number; y: number };

  type Drag =
    | {
        kind: "select";
        start: Point;
        mode: "replace" | "add" | "subtract";
        base: Uint8Array;
        moved: boolean;
      }
    | { kind: "moveSelection"; start: Point; base: Uint8Array }
    | {
        kind: "movePixels";
        start: Point;
        mask: Uint8Array;
        wholeCanvas: boolean;
        lifted: ImageData;
        background: ImageData;
      };

  let { swatches, value = $bindable(), original }: Props = $props();

  // Purposefully only get the first satch on load
  // svelte-ignore state_referenced_locally
  let color = $state(swatches?.[0] ?? "#4CAA47");
  let tool = $state<Tool>("pencil");

  // Reset the tool to pencil when changing the colour, except via the eyedropper
  let skipToolReset = false;
  $effect(() => {
    color;
    if (skipToolReset) {
      skipToolReset = false;
      return;
    }
    tool = "pencil";
  });

  let canvasEl = $state<HTMLCanvasElement>();
  let ctx: CanvasRenderingContext2D | null = null;
  let lastFile: File | undefined;
  let lastPixel: { x: number; y: number } | null = null;
  let isDrawing = false;
  let isCommitting = false;
  let pendingCommit = false;
  let drag: Drag | null = null;
  let selection = $state.raw<Uint8Array>(new Uint8Array(PIXEL_COUNT));

  const selectionPath = $derived.by(() => {
    const sel = (x: number, y: number) =>
      x >= 0 &&
      y >= 0 &&
      x < CANVAS_RESOLUTION &&
      y < CANVAS_RESOLUTION &&
      selection[y * CANVAS_RESOLUTION + x] === 1;
    let d = "";
    for (let y = 0; y < CANVAS_RESOLUTION; y++) {
      for (let x = 0; x < CANVAS_RESOLUTION; x++) {
        if (!sel(x, y)) {
          continue;
        }
        if (!sel(x, y - 1)) d += `M${x} ${y}h1`;
        if (!sel(x, y + 1)) d += `M${x} ${y + 1}h1`;
        if (!sel(x - 1, y)) d += `M${x} ${y}v1`;
        if (!sel(x + 1, y)) d += `M${x + 1} ${y}v1`;
      }
    }
    return d;
  });

  function rectMask(a: Point, b: Point): Uint8Array {
    const mask = new Uint8Array(PIXEL_COUNT);
    for (let y = Math.min(a.y, b.y); y <= Math.max(a.y, b.y); y++) {
      for (let x = Math.min(a.x, b.x); x <= Math.max(a.x, b.x); x++) {
        mask[y * CANVAS_RESOLUTION + x] = 1;
      }
    }
    return mask;
  }

  function offsetMask(mask: Uint8Array, dx: number, dy: number): Uint8Array {
    const out = new Uint8Array(PIXEL_COUNT);
    for (let y = 0; y < CANVAS_RESOLUTION; y++) {
      for (let x = 0; x < CANVAS_RESOLUTION; x++) {
        const tx = x + dx;
        const ty = y + dy;
        if (
          mask[y * CANVAS_RESOLUTION + x] &&
          tx >= 0 &&
          ty >= 0 &&
          tx < CANVAS_RESOLUTION &&
          ty < CANVAS_RESOLUTION
        ) {
          out[ty * CANVAS_RESOLUTION + tx] = 1;
        }
      }
    }
    return out;
  }

  $effect(() => {
    const signal = getAbortSignal();

    if (!canvasEl) {
      return;
    }
    if (!ctx) {
      ctx = canvasEl.getContext("2d");
      if (!ctx) {
        console.error("IconTextureEditor: unable to acquire 2d canvas context");
        return;
      }
      ctx.imageSmoothingEnabled = false;
    }

    const currentValue = value;
    if (currentValue === lastFile) {
      return;
    }

    if (!currentValue) {
      ctx.clearRect(0, 0, 16, 16);
      lastPixel = null;
      return;
    }

    const fileToLoad = currentValue;
    window
      .createImageBitmap(fileToLoad)
      .then((bitmap) => {
        if (ctx && value === fileToLoad && !signal.aborted) {
          ctx.clearRect(0, 0, 16, 16);
          ctx.drawImage(bitmap, 0, 0, 16, 16);
        }
        bitmap.close();
      })
      .catch(() => {});

    return () => {
      ctx = null;
    };
  });

  function pixelFromEvent(event: PointerEvent): Point {
    const rect = canvasEl!.getBoundingClientRect();
    const x = Math.floor(
      ((event.clientX - rect.left) / rect.width) * CANVAS_RESOLUTION,
    );
    const y = Math.floor(
      ((event.clientY - rect.top) / rect.height) * CANVAS_RESOLUTION,
    );
    return {
      x: Math.min(CANVAS_RESOLUTION - 1, Math.max(0, x)),
      y: Math.min(CANVAS_RESOLUTION - 1, Math.max(0, y)),
    };
  }

  function applyPick(pixel: PickedPixel) {
    if (pixel.transparent) {
      tool = "eraser";
      return;
    }
    skipToolReset = pixel.hex !== color;
    color = pixel.hex;
  }

  function paintPixel(x: number, y: number) {
    if (!ctx) {
      return;
    }
    if (tool === "pencil") {
      ctx.fillStyle = color;
      ctx.fillRect(x, y, 1, 1);
    } else if (tool === "eraser") {
      ctx.clearRect(x, y, 1, 1);
    }
  }

  function commit() {
    if (!canvasEl) {
      return;
    }
    if (isCommitting) {
      pendingCommit = true;
      return;
    }

    isCommitting = true;
    canvasEl.toBlob((blob) => {
      isCommitting = false;
      if (!blob) {
        if (pendingCommit) {
          pendingCommit = false;
          commit();
        }
        return;
      }
      const file = new File([blob], "item.png", { type: "image/png" });
      lastFile = file;
      value = file;
      if (pendingCommit) {
        pendingCommit = false;
        commit();
      }
    }, "image/png");
  }

  function startDrag(p: Point, event: PointerEvent) {
    if (tool === "select") {
      const mode = event.altKey
        ? "subtract"
        : (IS_MAC ? event.metaKey : event.ctrlKey)
          ? "add"
          : "replace";
      const base =
        mode === "replace" ? new Uint8Array(PIXEL_COUNT) : selection.slice();
      drag = { kind: "select", start: p, mode, base, moved: false };
    } else if (tool === "moveSelection") {
      drag = { kind: "moveSelection", start: p, base: selection.slice() };
    } else if (tool === "movePixels") {
      const wholeCanvas = !selection.includes(1);
      const mask = wholeCanvas
        ? new Uint8Array(PIXEL_COUNT).fill(1)
        : selection.slice();
      const background = ctx!.getImageData(
        0,
        0,
        CANVAS_RESOLUTION,
        CANVAS_RESOLUTION,
      );
      const lifted = new ImageData(CANVAS_RESOLUTION, CANVAS_RESOLUTION);
      for (let i = 0; i < PIXEL_COUNT; i++) {
        if (mask[i]) {
          for (let c = 0; c < 4; c++) {
            lifted.data[i * 4 + c] = background.data[i * 4 + c];
            background.data[i * 4 + c] = 0;
          }
        }
      }
      drag = {
        kind: "movePixels",
        start: p,
        mask,
        wholeCanvas,
        lifted,
        background,
      };
    }
  }

  function updateDrag(p: Point) {
    if (!drag) {
      return;
    }
    if (drag.kind === "select") {
      if (p.x !== drag.start.x || p.y !== drag.start.y) {
        drag.moved = true;
      }
      const rect = rectMask(drag.start, p);
      const next = drag.base.slice();
      for (let i = 0; i < PIXEL_COUNT; i++) {
        if (rect[i]) {
          next[i] = drag.mode === "subtract" ? 0 : 1;
        }
      }
      selection = next;
      return;
    }

    const dx = p.x - drag.start.x;
    const dy = p.y - drag.start.y;
    if (drag.kind === "moveSelection") {
      selection = offsetMask(drag.base, dx, dy);
      return;
    }

    const out = new ImageData(
      drag.background.data.slice(),
      CANVAS_RESOLUTION,
      CANVAS_RESOLUTION,
    );
    for (let y = 0; y < CANVAS_RESOLUTION; y++) {
      for (let x = 0; x < CANVAS_RESOLUTION; x++) {
        const s = y * CANVAS_RESOLUTION + x;
        const tx = x + dx;
        const ty = y + dy;
        if (
          !drag.mask[s] ||
          drag.lifted.data[s * 4 + 3] === 0 ||
          tx < 0 ||
          ty < 0 ||
          tx >= CANVAS_RESOLUTION ||
          ty >= CANVAS_RESOLUTION
        ) {
          continue;
        }
        const t = ty * CANVAS_RESOLUTION + tx;
        for (let c = 0; c < 4; c++) {
          out.data[t * 4 + c] = drag.lifted.data[s * 4 + c];
        }
      }
    }
    ctx!.putImageData(out, 0, 0);
    if (!drag.wholeCanvas) {
      selection = offsetMask(drag.mask, dx, dy);
    }
    commit();
  }

  function endDrag() {
    if (drag?.kind === "select" && drag.mode === "replace" && !drag.moved) {
      selection = new Uint8Array(PIXEL_COUNT);
    }
    drag = null;
  }

  function handlePointerDown(event: PointerEvent) {
    if (!ctx) {
      return;
    }
    event.preventDefault();
    const p = pixelFromEvent(event);
    if (tool === "eyedropper") {
      const pixel = pixelToPick(canvasEl!, p.x, p.y);
      if (pixel) {
        applyPick(pixel);
      }
      return;
    }
    canvasEl!.setPointerCapture(event.pointerId);
    if (
      tool === "select" ||
      tool === "moveSelection" ||
      tool === "movePixels"
    ) {
      startDrag(p, event);
      updateDrag(p);
      return;
    }
    isDrawing = true;
    lastPixel = p;
    paintPixel(p.x, p.y);
    commit();
  }

  function handlePointerMove(event: PointerEvent) {
    if (!ctx) {
      return;
    }
    if (drag) {
      updateDrag(pixelFromEvent(event));
      return;
    }
    if (!isDrawing) {
      return;
    }
    const p = pixelFromEvent(event);
    if (lastPixel && p.x === lastPixel.x && p.y === lastPixel.y) {
      return;
    }
    lastPixel = p;
    paintPixel(p.x, p.y);
    commit();
  }

  function handlePointerUp(event: PointerEvent) {
    if (drag) {
      endDrag();
      try {
        canvasEl!.releasePointerCapture(event.pointerId);
      } catch {}
      return;
    }
    if (!isDrawing) {
      return;
    }
    isDrawing = false;
    lastPixel = null;
    try {
      canvasEl!.releasePointerCapture(event.pointerId);
    } catch {}
  }
</script>

<div class="input-group">
  <div class="editor-grid">
    <div class="editor-canvas">
      <div class="canvas-wrap">
        <canvas
          bind:this={canvasEl}
          class={[
            "canvas",
            (tool === "moveSelection" || tool === "movePixels") &&
              "canvas-move",
          ]}
          width={CANVAS_RESOLUTION}
          height={CANVAS_RESOLUTION}
          onpointerdown={handlePointerDown}
          onpointermove={handlePointerMove}
          onpointerup={handlePointerUp}
          onpointercancel={handlePointerUp}
        ></canvas>
        {#if selectionPath}
          <svg
            class="selection"
            viewBox="0 0 {CANVAS_RESOLUTION} {CANVAS_RESOLUTION}"
            aria-hidden="true"
          >
            <path class="selection-under" d={selectionPath} />
            <path class="selection-ants" d={selectionPath} />
          </svg>
        {/if}
      </div>
      {#if original}
        <OriginalPicker
          file={original}
          active={tool === "eyedropper"}
          onPick={applyPick}
        />
      {/if}
    </div>
    <div class="editor-tools">
      <button
        class={[
          "button icon-button",
          tool === "pencil" ? "color-dynamic" : "color-disabled",
        ]}
        type="button"
        onclick={() => (tool = "pencil")}
        style="--dynamic-color: {color}"
      >
        <Edit />
      </button>
      <button
        class={["button icon-button", tool !== "eraser" && "color-disabled"]}
        type="button"
        onclick={() => (tool = "eraser")}
      >
        <InkEraser />
      </button>
      <button
        class={["button icon-button", tool !== "eyedropper" && "color-disabled"]}
        type="button"
        aria-label="Pick colour"
        onclick={() => (tool = "eyedropper")}
      >
        <Colorize />
      </button>
      <button
        class={["button icon-button", tool !== "select" && "color-disabled"]}
        type="button"
        aria-label="Rectangle select"
        title={SELECT_TITLE}
        onclick={() => (tool = "select")}
      >
        <Select />
      </button>
      <button
        class={[
          "button icon-button",
          tool !== "moveSelection" && "color-disabled",
        ]}
        type="button"
        aria-label="Move selection area"
        title="Move selection area"
        onclick={() => (tool = "moveSelection")}
      >
        <MoveSelection />
      </button>
      <button
        class={["button icon-button", tool !== "movePixels" && "color-disabled"]}
        type="button"
        aria-label="Move selected pixels"
        title="Move selected pixels"
        onclick={() => (tool = "movePixels")}
      >
        <DragPan />
      </button>
    </div>
    <div class="editor-color">
      <ColorPicker
        bind:hex={color}
        position="responsive"
        {swatches}
        isDialog={false}
      />
    </div>
  </div>
</div>

<style>
  .editor-grid {
    display: grid;
    grid-template-areas: "tools" "color" "canvas";
    gap: 0.5rem;
  }

  .editor-tools {
    grid-area: tools;

    display: flex;
    gap: 0.5rem;
  }
  .editor-color {
    grid-area: color;
  }
  .editor-canvas {
    grid-area: canvas;

    display: flex;
    gap: 0.5rem;
    align-items: center;
    justify-content: center;
  }

  @media (min-width: 560px) {
    .editor-grid {
      grid-template-columns: auto 1fr;
      grid-template-areas:
        "tools canvas"
        "color canvas";
    }
  }

  .canvas-wrap {
    position: relative;
    line-height: 0;
  }

  .selection {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    overflow: visible;
    pointer-events: none;
  }
  .selection path {
    fill: none;
    stroke-width: 1.5px;
    vector-effect: non-scaling-stroke;
    stroke-linecap: square;
  }
  .selection-under {
    stroke: #fff;
  }
  .selection-ants {
    stroke: #000;
    stroke-dasharray: 4 4;
    animation: marching-ants 0.6s linear infinite;
  }
  @keyframes marching-ants {
    to {
      stroke-dashoffset: -8;
    }
  }

  .canvas {
    background:
      linear-gradient(45deg, #eee 25%, #0000 25%, #0000 75%, #eee 75%) 0 0 /
        10px 10px,
      linear-gradient(45deg, #eee 25%, #0000 25%, #0000 75%, #eee 75%) 5px 5px /
        10px 10px,
      #fff;
    box-shadow: 0 0 10px #0004;
    width: 192px;
    height: 192px;
    image-rendering: pixelated;
    touch-action: none;
    cursor: crosshair;
  }
  .canvas-move {
    cursor: move;
  }
</style>
