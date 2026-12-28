import { expect, test } from "bun:test";
import { difference, needsReason, quantity, samples, update } from "../src/components/pro/inventory";

const [stationery, mailroom] = samples;
const [notebook, pen, ruler] = stationery.items;
const review = update(stationery, { type: "review" });
const explained = update(review, { type: "reason", sku: notebook.sku, value: "On display" });

test("only whole quantities from zero through 9999 can reach review", () => {
  expect(quantity("0")).toBe(0);
  expect(quantity("9999")).toBe(9999);
  expect(update(mailroom, { type: "review" })).toBe(mailroom);
  for (const value of ["", " ", "-1", "2.5", "1e2", "10pcs", "10000", "12\n"]) {
    expect(quantity(value)).toBeNull();
    const task = update(stationery, { type: "quantity", sku: pen.sku, value });
    expect(update(task, { type: "review" })).toBe(task);
    expect(update(task, { type: "submit" })).toBe(task);
  }
  const emptyShelf = update(stationery, { type: "quantity", sku: ruler.sku, value: "0" });
  expect(difference(emptyShelf.items[2])).toBe(-8);
  expect(update(emptyShelf, { type: "review" }).stage).toBe("review");
});

test("both shortages and overages require their own reason before a single receipt", () => {
  expect(review.items.map(difference)).toEqual([-2, 1, 0]);
  expect(explained.items.map(needsReason)).toEqual([false, true, false]);
  const blank = update(explained, { type: "reason", sku: pen.sku, value: "  " });
  expect(update(blank, { type: "submit" })).toBe(blank);
  const ready = update(blank, { type: "reason", sku: pen.sku, value: "Returned" });
  const receipt = update(ready, { type: "submit" });
  expect(receipt.stage).toBe("complete");
  expect(update(receipt, { type: "submit" })).toBe(receipt);
  expect(update(receipt, { type: "edit" })).toBe(receipt);
  expect(stationery.stage).toBe("count");
  expect(notebook.reason).toBe("");
});

test("corrections clear only the edited reason and matching counts need none", () => {
  let draft = update(explained, { type: "edit" });
  draft = update(draft, { type: "quantity", sku: pen.sku, value: "24" });
  expect(draft.items[0].reason).toBe("On display");
  draft = update(draft, { type: "quantity", sku: notebook.sku, value: "13" });
  expect(needsReason(draft.items[0])).toBe(true);
  draft = update(draft, { type: "quantity", sku: notebook.sku, value: "12" });
  expect(update(update(draft, { type: "review" }), { type: "submit" }).stage).toBe("complete");
});
