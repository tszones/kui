// Tells IndexNow about every address in the sitemap after a deploy, so the search engines it
// forwards to (Bing, Yandex, Seznam, Naver, and others) can fetch the pages sooner.
//
// The key is the name of the text file in public/, and the file holds the same word. Nothing is
// submitted until the live site answers with that file. A failure is a warning: the site is
// already live when this runs, and the next deploy submits everything again.
import { readdirSync, readFileSync } from "node:fs";
import { join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

export const site = "https://kui.tszones.com";
export const endpoint = "https://api.indexnow.org/indexnow";
export const mostAtOnce = 10_000;

const publicDir = fileURLToPath(new URL("../public", import.meta.url));

/** The key whose file in public/ holds it. */
export function keyIn(dir = publicDir): string {
  const name = readdirSync(dir).find((file) => /^[0-9a-f]{32}\.txt$/.test(file));
  if (!name) throw new Error("public/ has no IndexNow key file");
  const key = name.slice(0, -4);
  if (readFileSync(join(dir, name), "utf8").trim() !== key) throw new Error(`${name} does not hold its own name`);
  return key;
}

/** Every address in a sitemap, once. */
export function urlsIn(xml: string): string[] {
  return [...new Set([...xml.matchAll(/<loc>\s*([^<\s]+)\s*<\/loc>/g)].map((match) => match[1]))];
}

/** Splits a list into the largest batches IndexNow accepts. */
export function batches<T>(items: T[], size = mostAtOnce): T[][] {
  const out: T[][] = [];
  for (let i = 0; i < items.length; i += size) out.push(items.slice(i, i + size));
  return out;
}

export type Outcome = { ok: boolean; message: string };

/** Submits the addresses in batches. The key file has to answer on the live site first. */
export async function submit(key: string, urls: string[], request: typeof fetch = fetch): Promise<Outcome> {
  const keyLocation = `${site}/${key}.txt`;
  const live = await request(keyLocation, { signal: AbortSignal.timeout(5_000) }).catch(() => null);
  if (!live || live.status !== 200 || (await live.text()).trim() !== key) {
    return { ok: false, message: `the key file is not live at ${keyLocation} (HTTP ${live?.status ?? "no response"}); nothing was submitted` };
  }
  const parts = batches(urls);
  const statuses: number[] = [];
  for (const urlList of parts) {
    const response = await request(endpoint, {
      method: "POST",
      headers: { "content-type": "application/json; charset=utf-8" },
      body: JSON.stringify({ host: new URL(site).host, key, keyLocation, urlList }),
      signal: AbortSignal.timeout(8_000),
    }).catch(() => null);
    if (!response) return { ok: false, message: `IndexNow did not answer for ${urlList.length} of ${urls.length} addresses` };
    statuses.push(response.status);
    if (response.status !== 200 && response.status !== 202) {
      const detail = (await response.text().catch(() => "")).trim().slice(0, 200);
      return { ok: false, message: `IndexNow answered ${response.status}${detail ? ` (${detail})` : ""} for ${urlList.length} of ${urls.length} addresses` };
    }
  }
  return { ok: true, message: `submitted ${urls.length} addresses in ${parts.length} request(s); IndexNow answered ${statuses.join(", ")}` };
}

async function main(): Promise<void> {
  try {
    const key = keyIn();
    const map = await fetch(`${site}/sitemap.xml`, { signal: AbortSignal.timeout(10_000) });
    if (map.status !== 200) throw new Error(`sitemap.xml answered ${map.status}`);
    const urls = urlsIn(await map.text());
    if (urls.length === 0) throw new Error("sitemap.xml lists no addresses");
    const outcome = await submit(key, urls);
    (outcome.ok ? console.log : console.warn)(`[indexnow] ${outcome.ok ? "" : "warning: "}${outcome.message}`);
  } catch (error) {
    console.warn(`[indexnow] warning: ${error instanceof Error ? error.message : String(error)}`);
  }
  // A pending request must not hold a deploy open.
  process.exit(0);
}

if (process.argv[1] && fileURLToPath(import.meta.url) === resolve(process.argv[1])) await main();
