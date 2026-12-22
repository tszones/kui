import { chromium, firefox, webkit } from "playwright";
export const BASE = process.env.BASE ?? "http://127.0.0.1:4317";
const engines = { chromium, firefox, webkit };
export async function launch(name = "chromium", options = {}) {
  return engines[name].launch(name === "chromium" ? { ignoreDefaultArgs: ["--hide-scrollbars"], ...options } : options);
}
export const box = (page, name) => page.locator(`[data-preview="${name}"]`);
export async function run(page, name, how = "hover") {
  const preview = box(page, name);
  await preview.scrollIntoViewIfNeeded();
  if (how === "hover") await preview.hover(); else if (how === "tap") await preview.tap(); else await preview.locator("button").focus();
  const t = Date.now();
  await page.waitForFunction((n) => document.querySelector(`[data-preview="${n}"]`).dataset.state === "live", name, { timeout: 60000 });
  return Date.now() - t;
}
export function watch(page) { const errors = []; page.on("console", (m) => (m.type() === "error" || m.type() === "warning") && !/^Generated path|GL Driver Message|was preloaded using link preload|exception handling 'try' instruction is deprecated/.test(m.text()) && errors.push(m.text().slice(0, 400))); page.on("pageerror", (e) => errors.push("PAGEERROR " + String(e).slice(0, 600))); return errors; }
