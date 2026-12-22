/** Imports that are folded and in the selection, also when it starts or ends on their row. */
function foldedIn(selection: Selection | null): HTMLDetailsElement[] {
  if (!selection || selection.isCollapsed) return [];
  return [...document.querySelectorAll<HTMLDetailsElement>(".kui-imports:not([open])")].filter((imports) => selection.containsNode(imports, true));
}

/** Browsers leave out what is folded when they copy a selection, so nobody would notice that the imports are missing. */
function copySelected(event: ClipboardEvent) {
  const selection = getSelection();
  const folded = foldedIn(selection);
  if (!selection || folded.length === 0) return;

  const range = selection.getRangeAt(0).cloneRange();
  const { commonAncestorContainer: parent } = range;
  if (event.clipboardData && (parent instanceof Element ? parent : parent.parentElement)?.closest("pre")) {
    for (const imports of folded) {
      if (imports.contains(range.startContainer)) range.setStartBefore(imports);
      if (imports.contains(range.endContainer)) range.setEndAfter(imports);
    }
    event.clipboardData.setData("text/plain", range.toString());
    event.preventDefault();
    return;
  }

  // More than one block of code. The browser copies that, and the imports are open while it reads the page, but not drawn.
  for (const imports of folded) imports.open = true;
  requestAnimationFrame(() => {
    for (const imports of folded) imports.open = false;
  });
}

/** Browsers do not color drawn text such as `import ...` when it is selected. */
function markSelected() {
  const selected = new Set(foldedIn(getSelection()));
  for (const imports of document.querySelectorAll<HTMLDetailsElement>(".kui-imports")) imports.toggleAttribute("data-selected", selected.has(imports));
}

/** Makes folded imports part of what is selected and copied, as in an editor. */
export function selectFoldedImports() {
  document.addEventListener("copy", copySelected);
  document.addEventListener("selectionchange", markSelected);
  return () => {
    document.removeEventListener("copy", copySelected);
    document.removeEventListener("selectionchange", markSelected);
  };
}
