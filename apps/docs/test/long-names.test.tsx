import { expect, test } from "bun:test";
import type { ReactNode } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { wrapLongNames } from "../src/lib/long-names";

/** Every place where a line may end, as `|`, and the parts that stay whole when they fit on a line, in brackets. */
const shown = (node: ReactNode) =>
  renderToStaticMarkup(wrapLongNames(node)).replaceAll("<wbr/>", "|").replace(/<span[^>]*>(.*?)<\/span>/g, "[$1]");

test("long names wrap after a dot and before a capital", () => {
  expect(shown("Modifier.kuiWindowDragArea")).toBe("[Modifier.][kui|Window|Drag|Area]");
  expect(shown(<code>LocalKuiButtonContentColor.current</code>)).toBe("<code>[Local|Kui|Button|Content|Color.][current]</code>");
});

test("a list of names wraps between them first, and other headings stay as they are", () => {
  expect(shown("KuiDialogHeader, KuiDialogDescription")).toBe("KuiDialogHeader, [Kui|Dialog|Description]");
  expect(shown("Confirm something destructive on iOS")).toBe("Confirm something destructive on iOS");
});
