import type { Action } from "svelte/action";

function accepts(accept: string, file: File): boolean {
  const rules = accept
    .split(",")
    .map((rule) => rule.trim().toLowerCase())
    .filter(Boolean);
  if (rules.length === 0) {
    return true;
  }
  const name = file.name.toLowerCase();
  const type = file.type.toLowerCase();
  return rules.some((rule) =>
    rule.startsWith(".")
      ? name.endsWith(rule)
      : rule.endsWith("/*")
        ? type.startsWith(rule.slice(0, -1))
        : type === rule,
  );
}

export const dropzone: Action<HTMLLabelElement> = (label) => {
  const hasFiles = (event: DragEvent) =>
    event.dataTransfer?.types.includes("Files") ?? false;

  const onDragOver = (event: DragEvent) => {
    if (!hasFiles(event)) return;
    event.preventDefault();
    label.classList.add("drag-over");
  };
  const onDragLeave = () => label.classList.remove("drag-over");
  const onDrop = (event: DragEvent) => {
    label.classList.remove("drag-over");
    if (!hasFiles(event)) return;
    event.preventDefault();
    const input = label.control;
    if (!(input instanceof HTMLInputElement) || input.type !== "file") return;
    const file = Array.from(event.dataTransfer?.files ?? []).find((f) =>
      accepts(input.accept, f),
    );
    if (!file) return;
    const dt = new DataTransfer();
    dt.items.add(file);
    input.files = dt.files;
    input.dispatchEvent(new Event("change", { bubbles: true }));
  };

  label.addEventListener("dragover", onDragOver);
  label.addEventListener("dragleave", onDragLeave);
  label.addEventListener("drop", onDrop);
  return {
    destroy() {
      label.removeEventListener("dragover", onDragOver);
      label.removeEventListener("dragleave", onDragLeave);
      label.removeEventListener("drop", onDrop);
    },
  };
};
