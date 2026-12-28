// With playwright-core and its Chromium installed, run against the local site:
// node scripts/check-inventory-focus.cjs http://127.0.0.1:4317
const assert = require("node:assert/strict");
const { chromium } = require("playwright-core");

async function check(page) {
  const { keyboard } = page;
  const review = "Review count";
  const submit = "Simulate submission";
  const first = "Reason for Grid notebook";
  const second = "Reason for Ink pen";

  // Locator actions would scroll the target into view and hide the bug.
  async function tabTo(name, interval = 0) {
    for (let i = 0; i < 40; i++) {
      await keyboard.press("Tab");
      const reached = await page.evaluate((text) => {
        const el = document.activeElement;
        return (el.getAttribute("aria-label") || el.labels?.[0]?.textContent || el.innerText.trim()) === text;
      }, name);
      if (interval) await page.waitForTimeout(interval);
      if (reached) return;
    }
    assert.fail(`Could not tab to ${name}`);
  }

  async function expectError(name) {
    await keyboard.press("Enter");
    // Check after a pending Tab scroll would have finished, without moving the pointer or focus.
    await page.waitForTimeout(1100);
    const result = await page.evaluate(() => {
      const input = document.querySelector('main input[aria-invalid="true"]');
      const row = input.closest("li");
      const label = row.querySelector("label");
      const text = new Range();
      text.selectNodeContents(label.firstChild);
      const error = row.querySelector('[role="alert"], [aria-live="polite"]');
      const header = document.querySelector("header").getBoundingClientRect();
      function exposed(node, box = node.getBoundingClientRect()) {
        const hit = document.elementFromPoint(box.x + box.width / 2, box.y + box.height / 2);
        return box.top >= header.bottom && box.bottom <= innerHeight && node.contains(hit);
      }
      return {
        name: input.getAttribute("aria-label") || label.textContent,
        focused: document.activeElement === input,
        visible: exposed(label, text.getBoundingClientRect()) && exposed(input) && exposed(error),
      };
    });
    assert.deepEqual(result, { name, focused: true, visible: true });
  }

  async function repeatError(button, field, value) {
    // Keep the same error and centered row. Submit both before the first scroll frame and during motion.
    for (const gap of [0, 10, 0, 50, 80, 100, 0, 10, 0]) {
      await tabTo(button);
      if (gap) await page.waitForTimeout(gap);
      await expectError(field);
    }
    // The next keystroke must reach the field even if no animation frame has run yet.
    await tabTo(button);
    await keyboard.press("Enter");
    await keyboard.type(value);
    assert.equal(await page.getByLabel(field, { exact: true }).inputValue(), value);
  }

  for (const interval of [100, 0, 50, 80, 125, 180, 380]) {
    await page.goto("/pro");
    await page.evaluate(() => document.fonts.ready);
    await tabTo(review);
    if (interval) await page.waitForTimeout(500);
    await keyboard.press("Enter");
    if (interval) await page.waitForTimeout(650);
    await tabTo(submit, interval);
    await expectError(first);
    if (interval !== 100) continue;

    await repeatError(submit, first, "Display");
    await tabTo(submit);
    await expectError(second);
    await repeatError(submit, second, "Return");
    await tabTo("Edit counts");
    await keyboard.press("Enter");
    await tabTo("Grid notebook");
    await keyboard.press("Backspace");
    await tabTo(review);
    await expectError("Grid notebook");
    await repeatError(review, "Grid notebook", "0");
  }
}

async function main() {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({ baseURL: process.argv[2], viewport: { width: 320, height: 740 }, reducedMotion: "no-preference" });
    await check(page);
  } finally {
    await browser.close();
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
