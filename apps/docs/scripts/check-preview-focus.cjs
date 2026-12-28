// With playwright-core and Chromium installed, run against the local docs site:
// node scripts/check-preview-focus.cjs http://127.0.0.1:4317
const assert = require("node:assert/strict");
const { chromium } = require("playwright-core");

async function check(page) {
  // Hold the first download until focus has left the Run button.
  let resume;
  const ready = new Promise((resolve) => {
    resume = resolve;
  });
  await page.route("**/*.wasm", async (route) => {
    await ready;
    await route.continue();
  });
  await page.goto("/docs/components/button-group");
  const split = page.locator('[data-preview="ButtonGroupSplit"]');
  const tabs = split.locator("../..");
  const tab = (name) => tabs.getByRole("tab", { name, exact: true });
  const canvas = split.locator("canvas");
  const focused = () => canvas.evaluate((el) => el.getRootNode().activeElement === el);
  const center = () => split.evaluate((el) => el.scrollIntoView({ block: "center", behavior: "instant" }));
  // The button row stays 103px below the canvas top when the menu grows the preview.
  // Its accessibility overlay can still be at the old scroll position after switching tabs.
  const tap = async (offset) => {
    const box = await canvas.boundingBox();
    await page.touchscreen.tap(box.x + box.width / 2 + offset, box.y + 103);
  };
  const send = -18;
  const arrow = 29;
  const menu = split.getByText("Send tomorrow", { exact: true });
  await center();
  await split.getByRole("button", { name: "Run this example" }).tap({ position: { x: 14, y: 14 } });
  await page.locator('[data-preview="ButtonGroupSplit"][data-state="loading"]').waitFor();
  await tab("Preview").tap();
  resume();
  await page.locator('[data-preview="ButtonGroupSplit"][data-state="live"]').waitFor();
  assert.equal(await tab("Preview").evaluate((el) => document.activeElement === el), true);

  for (const dark of [false, true]) {
    if (dark) await page.getByRole("button", { name: "Toggle theme" }).tap();
    await tab("Code").tap();
    await tab("Preview").tap();
    await center();
    assert.equal(await focused(), false);
    await tap(send);
    await split.getByText("Sent", { exact: true }).waitFor();
    await tap(arrow);
    await menu.waitFor();
    assert.equal(await focused(), true);
    const scroll = await page.evaluate(() => scrollY);
    await page.keyboard.press("ArrowDown");
    await page.keyboard.press("Enter");
    await split.getByText("Scheduled for tomorrow", { exact: true }).waitFor();
    assert.equal(await page.evaluate(() => scrollY), scroll);
    assert.equal(await focused(), true);

    await tap(arrow);
    await menu.waitFor();
    await page.keyboard.press("Escape");
    await menu.waitFor({ state: "hidden" });
    assert.equal(await focused(), true);
    await page.keyboard.press("Tab");
    assert.equal(await focused(), false);
    await page.keyboard.press("Shift+Tab");
    assert.equal(await focused(), true);
  }
}

async function main() {
  const browser = await chromium.launch({ args: ["--enable-unsafe-swiftshader"] });
  try {
    const page = await browser.newPage({ baseURL: process.argv[2], viewport: { width: 320, height: 844 }, isMobile: true, hasTouch: true, colorScheme: "light" });
    await check(page);
  } finally {
    await browser.close();
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
