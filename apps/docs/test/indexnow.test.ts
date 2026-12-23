import { expect, test } from "bun:test";
import { mkdtempSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { batches, endpoint, keyIn, mostAtOnce, site, submit, urlsIn } from "../scripts/indexnow";

const key = keyIn();
const reply = (status: number, body = "") => new Response(body, { status });

function fakeFetch(status = 202) {
  const calls: { url: string; init?: RequestInit }[] = [];
  const request = (async (input: string | URL | Request, init?: RequestInit) => {
    const url = typeof input === "string" ? input : input instanceof URL ? input.href : input.url;
    calls.push({ url, init });
    if (url === `${site}/${key}.txt`) return reply(200, key);
    return reply(status);
  }) as typeof fetch;
  return { calls, request };
}

test("the key file in public/ is its own content", () => {
  expect(key).toMatch(/^[0-9a-f]{32}$/);
  expect(key.length).toBeGreaterThanOrEqual(8);
  expect(key.length).toBeLessThanOrEqual(128);
});

test("a key file whose content differs is refused", () => {
  const dir = mkdtempSync(join(tmpdir(), "indexnow-"));
  writeFileSync(join(dir, `${"a".repeat(32)}.txt`), "something else");
  expect(() => keyIn(dir)).toThrow();
});

test("every address in a sitemap is listed once", () => {
  const xml = `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url><loc>${site}</loc><lastmod>2026-12-23</lastmod></url>
  <url><loc>${site}/docs</loc></url>
  <url><loc>${site}/docs</loc></url>
</urlset>`;
  expect(urlsIn(xml)).toEqual([site, `${site}/docs`]);
  expect(urlsIn("<urlset></urlset>")).toEqual([]);
});

test("a list is split into the largest batches IndexNow takes", () => {
  expect(mostAtOnce).toBe(10_000);
  expect(batches([1, 2, 3, 4, 5], 2)).toEqual([[1, 2], [3, 4], [5]]);
  expect(batches([], 2)).toEqual([]);
});

test("nothing is submitted before the key file is live", async () => {
  const request = (async (input: string | URL | Request) => {
    const url = typeof input === "string" ? input : input instanceof URL ? input.href : input.url;
    return url.endsWith(".txt") ? reply(404) : reply(200);
  }) as typeof fetch;
  const outcome = await submit(key, [`${site}/`], request);
  expect(outcome.ok).toBe(false);
  expect(outcome.message).toContain("not live");
});

test("nothing is submitted when the key file holds another word", async () => {
  const request = (async (input: string | URL | Request) => {
    const url = typeof input === "string" ? input : input instanceof URL ? input.href : input.url;
    return url.endsWith(".txt") ? reply(200, "another key") : reply(200);
  }) as typeof fetch;
  const outcome = await submit(key, [`${site}/`], request);
  expect(outcome.ok).toBe(false);
  expect(outcome.message).toContain("not live");
});

test("the submission carries the host, key, key location, and addresses", async () => {
  const { calls, request } = fakeFetch(200);
  const urls = [`${site}/`, `${site}/docs`];
  const outcome = await submit(key, urls, request);
  expect(outcome.ok).toBe(true);
  expect(outcome.message).toContain("2 addresses");
  const post = calls.find(({ url }) => url === endpoint);
  expect(post?.init?.method).toBe("POST");
  expect(JSON.parse(String(post?.init?.body))).toEqual({
    host: "kui.tszones.com",
    key,
    keyLocation: `${site}/${key}.txt`,
    urlList: urls,
  });
});

test("a 202 counts as submitted", async () => {
  const { request } = fakeFetch(202);
  const outcome = await submit(key, [`${site}/`], request);
  expect(outcome.ok).toBe(true);
  expect(outcome.message).toContain("202");
});

test("a refusal is reported and does not throw", async () => {
  const { request } = fakeFetch(422);
  const outcome = await submit(key, [`${site}/`], request);
  expect(outcome.ok).toBe(false);
  expect(outcome.message).toContain("422");
});

test("more than 10000 addresses are sent in more than one request", async () => {
  const { calls, request } = fakeFetch(200);
  const urls = Array.from({ length: 10_001 }, (_, i) => `${site}/page-${i}`);
  const outcome = await submit(key, urls, request);
  expect(outcome.ok).toBe(true);
  const posts = calls.filter(({ url }) => url === endpoint);
  expect(posts.map(({ init }) => JSON.parse(String(init?.body)).urlList.length)).toEqual([10_000, 1]);
});

test("no answer from IndexNow is a warning", async () => {
  const request = (async (input: string | URL | Request) => {
    const url = typeof input === "string" ? input : input instanceof URL ? input.href : input.url;
    if (url.endsWith(".txt")) return reply(200, key);
    throw new Error("timed out");
  }) as typeof fetch;
  const outcome = await submit(key, [`${site}/`], request);
  expect(outcome.ok).toBe(false);
  expect(outcome.message).toContain("did not answer");
});
