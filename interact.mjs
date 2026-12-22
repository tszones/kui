// node interact.mjs <engine> [light|dark]: click, type and use the keyboard in the six interactive previews.
import { launch, box, run, watch, BASE } from "./lib.mjs";
const [, , engine = "chromium", scheme = "light"] = process.argv;
const b = await launch(engine); const c = await b.newContext({ viewport: { width: 1440, height: 1000 }, colorScheme: scheme });
const results = []; const check = (what, ok, detail = "") => { results.push(ok); console.log(`${ok ? "ok  " : "FAIL"} ${what}${ok ? "" : " — " + JSON.stringify(detail)}`); };
const settle = (p, ms = 250) => p.waitForTimeout(ms);
/** Where the browser's focus is: inside the preview, or the element outside. */
const focusAt = (p, name) => p.evaluate((n) => { const h = document.querySelector(`[data-preview="${n}"]`); const a = document.activeElement; return h.contains(a) ? "inside" : a === document.body ? "body" : (a.getAttribute("aria-label") || a.textContent || a.tagName).trim().slice(0, 40); }, name);
async function open(slug, name) {
  const p = await c.newPage(); const errors = watch(p); await p.goto(`${BASE}/docs/components/${slug}`, { waitUntil: "networkidle" }); await p.waitForTimeout(400);
  const ms = await run(p, name); await settle(p); return { p, errors, v: box(p, name), ms };
}
async function clickOn(p, target, dx) { const r = await target.boundingBox(); await p.mouse.move(r.x + (dx ?? r.width / 2), r.y + r.height / 2); await settle(p, 60); await p.mouse.click(r.x + (dx ?? r.width / 2), r.y + r.height / 2); await settle(p); }
/** From the last focusable element before the preview. */
async function tabIn(p, name) {
  await p.mouse.move(5, 5);
  await p.evaluate((n) => { const h = document.querySelector(`[data-preview="${n}"]`); const all = [...document.querySelectorAll('a[href],button,input,[tabindex="0"]')].filter((e) => !h.contains(e) && e.offsetParent && h.compareDocumentPosition(e) & Node.DOCUMENT_POSITION_PRECEDING); all.at(-1).focus(); }, name);
  await p.keyboard.press("Tab"); await settle(p);
}
const tab = engine === "webkit" ? "Tab" : "Tab";
const done = async (p, errors, what) => { check(`${what}: no console errors`, errors.length === 0, errors); await p.close(); };

const suites = {
  async button() {
    const { p, errors, v, ms } = await open("button", "ButtonLoading"); console.log("live after", ms, "ms");
    const button = v.locator("[role=button]"); const state = () => button.first().evaluate((e) => [e.getAttribute("aria-label"), e.textContent, e.getAttribute("aria-disabled")].join("|"));
    const differs = async (from) => { let now; for (let i = 0; i < 12 && (now = await state()) === from; i++) await settle(p, 100); return now; }; const before = await state(); await clickOn(p, button.first()); const during = await differs(before);
    check("button: a click starts loading", before !== during, [before, during]);
    await p.waitForTimeout(2600); check("button: and it comes back", (await state()) === before, await state());
    await tabIn(p, "ButtonLoading"); check("button: Tab enters", (await focusAt(p, "ButtonLoading")) === "inside", await focusAt(p, "ButtonLoading"));
    await p.keyboard.press("Enter"); check("button: Enter presses it", (await differs(before)) !== before, await state()); await p.waitForTimeout(2600);
    let n = 0; while ((await focusAt(p, "ButtonLoading")) === "inside" && n++ < 4) { await p.keyboard.press("Tab"); await settle(p, 150); } check("button: Tab leaves after loading took the focus away", n <= 2, n); console.log("     Tab presses", n);
    const q = await open("button", "ButtonExample"); await tabIn(q.p, "ButtonExample"); const stops = [await focusAt(q.p, "ButtonExample")]; for (let i = 0; i < 2; i++) { await q.p.keyboard.press("Tab"); await settle(q.p); stops.push(await focusAt(q.p, "ButtonExample")); }
    check("button: two buttons, then Tab leaves", stops[0] === "inside" && stops[1] === "inside" && !["inside", "body"].includes(stops[2]), stops);
    await q.p.keyboard.press("Shift+Tab"); await settle(q.p); const again = await focusAt(q.p, "ButtonExample"); for (let i = 0; i < 2; i++) { await q.p.keyboard.press("Shift+Tab"); await settle(q.p); } const front = await focusAt(q.p, "ButtonExample"); check("button: Shift+Tab goes all the way back", again === "inside" && !["inside", "body"].includes(front), [again, front]); await done(q.p, q.errors, "button example");
    await done(p, errors, "button");
  },
  async toggles() {
    for (const [slug, name, role] of [["checkbox", "CheckboxStates", "checkbox"], ["switch", "SwitchStates", "switch"]]) {
      const { p, errors, v } = await open(slug, name); const items = v.locator(`[role=${role}]`);
      const states = () => items.evaluateAll((l) => l.map((e) => e.getAttribute("aria-checked")).join());
      const becomes = async (what, want) => { let now; for (let i = 0; i < 20 && (now = await states()) !== want; i++) await settle(p, 100); check(what, now === want, now); };
      check(`${slug}: starts`, (await states()) === "true,false,true,false", await states());
      await clickOn(p, items.nth(1)); await becomes(`${slug}: click on`, "true,true,true,false");
      await clickOn(p, items.nth(2)); await settle(p, 400); check(`${slug}: disabled ignores a click`, (await states()) === "true,true,true,false", await states());
      await tabIn(p, name); await p.keyboard.press("Space"); await becomes(`${slug}: Tab, Space toggles the first`, "false,true,true,false");
      await p.keyboard.press("Tab"); await settle(p); await p.keyboard.press("Space"); await becomes(`${slug}: Tab, Space toggles the second`, "false,false,true,false");
      await p.keyboard.press("Tab"); await settle(p); const out = await focusAt(p, name); check(`${slug}: Tab leaves, past the disabled ones`, out !== "inside" && out !== "body", out);
      await p.keyboard.press("Shift+Tab"); await settle(p); await p.keyboard.press("Space"); await becomes(`${slug}: Shift+Tab comes back to the last one`, "false,true,true,false");
      await p.keyboard.press("Shift+Tab"); await settle(p); await p.keyboard.press("Shift+Tab"); await settle(p); const back = await focusAt(p, name); check(`${slug}: Shift+Tab leaves at the front`, back !== "inside" && back !== "body", back);
      await done(p, errors, slug);
    }
  },
  async radio() {
    const { p, errors, v } = await open("radio-group", "RadioGroupExample"); const items = v.locator("[role=radio]");
    const states = () => items.evaluateAll((l) => l.map((e) => e.getAttribute("aria-checked") ?? e.getAttribute("aria-selected")).join());
    const start = await states(); await clickOn(p, items.nth(2)); await settle(p, 400); const clicked = await states(); check("radio: click selects Team", clicked !== start, [start, clicked]);
    await tabIn(p, "RadioGroupExample"); await p.keyboard.press("Space"); await settle(p); await settle(p, 400); const spaced = await states(); check("radio: Tab, Space selects Free", spaced !== clicked, [clicked, spaced]); console.log("     radio states", start, clicked, spaced);
    let n = 0; while ((await focusAt(p, "RadioGroupExample")) === "inside" && n++ < 6) { await p.keyboard.press("Tab"); await settle(p, 120); } check("radio: Tab leaves", n > 0 && n < 6, n);
    await done(p, errors, "radio");
  },
  async fields() {
    for (const [slug, name] of [["input", "InputExample"], ["textarea", "TextareaExample"]]) {
      const { p, errors, v } = await open(slug, name); const field = v.locator("[role=textbox]"); const text = () => field.first().evaluate((e) => e.textContent); const reads = async (want) => { for (let i = 0; i < 30; i++) { if ((await text()) === want) return true; await p.waitForTimeout(50); } return false; };
      await clickOn(p, field.first()); await p.keyboard.type("ada@kui.dev", { delay: 25 }); await settle(p); check(`${slug}: click and type`, await reads("ada@kui.dev"), await text());
      await p.keyboard.press("Backspace"); await p.keyboard.press("Home"); await p.keyboard.type("x"); await settle(p); check(`${slug}: Backspace, Home`, await reads("xada@kui.de"), await text());
      await p.keyboard.press("ControlOrMeta+a"); await settle(p, 120); await p.keyboard.type("new", { delay: 25 }); await settle(p); check(`${slug}: select all and replace`, await reads("new"), await text());
      if (slug === "textarea") { await p.keyboard.press("Enter"); await settle(p, 120); await p.keyboard.type("line", { delay: 25 }); await settle(p); check("textarea: Enter breaks the line", await reads("new\nline"), await text()); }
      await p.keyboard.press("Tab"); await settle(p); const out = await focusAt(p, name); check(`${slug}: Tab leaves`, out !== "inside" && out !== "body", out);
      await p.keyboard.press("Shift+Tab"); await settle(p); check(`${slug}: Shift+Tab comes back`, (await focusAt(p, name)) === "inside", await focusAt(p, name));
      await p.keyboard.type("!"); await settle(p); check(`${slug}: and typing goes on`, (await text()).includes("!"), await text());
      await p.keyboard.press("Shift+Tab"); await settle(p); const back = await focusAt(p, name); check(`${slug}: Shift+Tab leaves at the front`, back !== "inside" && back !== "body", back);
      await done(p, errors, slug);
    }
  },
};
const only = process.argv[4]?.split(","); await Promise.allSettled(Object.entries(suites).filter(([key]) => !only || only.includes(key)).map(([key, suite]) => suite().catch((e) => { check(`${key} ran to the end`, false, String(e).slice(0, 300)); })));
console.log(`${engine} ${scheme}: ${results.filter(Boolean).length}/${results.length}`); await b.close(); process.exit(results.every(Boolean) ? 0 : 1);
