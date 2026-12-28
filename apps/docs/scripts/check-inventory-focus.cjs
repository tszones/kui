// Run with playwright-core and its Chromium installed, against the local site:
// node scripts/check-inventory-focus.cjs http://127.0.0.1:4317
const assert = require("node:assert/strict");
const { chromium } = require("playwright-core");

async function check(page, interval) {
  await page.goto("/pro");
  await page.evaluate(() => document.fonts.ready);

  // Locator actions would scroll the target into view and hide the bug.
  async function activate(name, delay) {
    for (let i = 0; i < 40; i++) {
      await page.keyboard.press("Tab");
      const reached = await page.evaluate((text) => {
        const target = document.activeElement;
        return target.matches("button") && target.innerText.trim() === text;
      }, name);
      if (delay) await page.waitForTimeout(delay);
      if (reached) {
        if (interval && name === "Review count") await page.waitForTimeout(500);
        await page.keyboard.press("Enter");
        return;
      }
    }
    assert.fail(`Could not tab to ${name}`);
  }

  async function submit(item) {
    await activate("Simulate submission", interval);
    // Observe the final viewport as well as focus. An earlier Tab scroll can outlast validation.
    await page.waitForTimeout(1100);
    const result = await page.evaluate(() => {
      const input = document.querySelector('input[aria-invalid="true"]');
      const label = input.closest("label");
      const error = document.getElementById(input.getAttribute("aria-describedby"));
      const header = document.querySelector("header").getBoundingClientRect();
      const visible = [input, label, error].every((node) => {
        const box = node.getBoundingClientRect();
        const hit = document.elementFromPoint(box.x + box.width / 2, box.y + box.height / 2);
        return box.top >= header.bottom && box.bottom <= innerHeight && node.contains(hit);
      });
      return { name: input.getAttribute("aria-label"), focused: document.activeElement === input, visible };
    });
    assert.deepEqual(result, { name: `Reason for ${item}`, focused: true, visible: true });
    await page.keyboard.type("Moved");
    assert.equal(await page.getByLabel(`Reason for ${item}`).inputValue(), "Moved");
  }

  await activate("Review count", 0);
  if (interval) await page.waitForTimeout(650);
  await submit("Grid notebook");
  await submit("Ink pen");
}

async function main() {
  const browser = await chromium.launch();
  try {
    for (const interval of [0, 50, 80, 100, 125, 180, 380]) {
      const page = await browser.newPage({ baseURL: process.argv[2], viewport: { width: 320, height: 740 }, reducedMotion: "no-preference" });
      await check(page, interval);
      await page.close();
    }
  } finally {
    await browser.close();
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
