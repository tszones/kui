// node swap.mjs <slug> <Name> <light|dark> [width] [dpr]: every frame Chromium composites while the picture becomes the running example.
import { mkdirSync, rmSync, writeFileSync } from "node:fs"; import { PNG } from "pngjs"; import pixelmatch from "pixelmatch"; import { launch, box, BASE } from "./lib.mjs";
const [, , slug = "button", name = "ButtonExample", scheme = "light", width = "1440", dpr = "2"] = process.argv;
const out = `${process.env.TMPDIR}/swap/${name}-${scheme}-${width}@${dpr}`; rmSync(out, { recursive: true, force: true }); mkdirSync(out, { recursive: true });
const b = await launch(); const c = await b.newContext({ viewport: { width: +width, height: 900 }, colorScheme: scheme, deviceScaleFactor: +dpr }); const p = await c.newPage();
await p.goto(`${BASE}/docs/components/${slug}`, { waitUntil: "networkidle" }); const v = box(p, name); await v.scrollIntoViewIfNeeded(); await p.waitForTimeout(300);
const r = await v.boundingBox(); const cdp = await c.newCDPSession(p); const frames = [];
cdp.on("Page.screencastFrame", (f) => { frames.push({ t: f.metadata.timestamp, data: f.data }); void cdp.send("Page.screencastFrameAck", { sessionId: f.sessionId }); });
await cdp.send("Page.startScreencast", { format: "png", everyNthFrame: 1, maxWidth: +width * +dpr, maxHeight: 900 * +dpr }); await p.waitForTimeout(200);
const [ax, ay] = (process.env.AT ?? "4,4").split(",").map(Number); await p.mouse.move(r.x + ax, r.y + ay); await p.waitForFunction((n) => document.querySelector(`[data-preview="${n}"]`).dataset.state === "live", name, { timeout: 30000 }); await p.waitForTimeout(700); await cdp.send("Page.stopScreencast");
const crop = (data) => { const png = PNG.sync.read(Buffer.from(data, "base64")); const s = png.width / +width; const x = Math.ceil(r.x * s) + 2, y = Math.ceil(r.y * s) + 2, w = Math.floor(r.width * s) - 6, h = Math.floor(r.height * s) - 6; const part = new PNG({ width: w, height: h }); PNG.bitblt(png, part, x, y, w, h, 0, 0); return part; };
const crops = frames.map((f) => crop(f.data)); const first = crops[0], last = crops.at(-1); let previous;
const diff = (a, z) => pixelmatch(a.data, z.data, null, a.width, a.height, { threshold: 0.1 });
crops.forEach((frame, i) => { const row = [i, Math.round((frames[i].t - frames[0].t) * 1000) + "ms", "from picture", diff(first, frame), "from live", diff(last, frame)].join(" "); const key = PNG.sync.write(frame).toString("base64"); if (key !== previous) { console.log(row); writeFileSync(`${out}/${String(i).padStart(3, "0")}.png`, PNG.sync.write(frame)); } previous = key; });
let largest = 0; for (let i = 0; i < first.data.length; i++) largest = Math.max(largest, Math.abs(first.data[i] - last.data[i])); console.log(`${name} ${scheme} ${width}@${dpr}: ${frames.length} frames; picture against live: ${diff(first, last)} pixels, largest channel difference ${largest}`); await b.close();
