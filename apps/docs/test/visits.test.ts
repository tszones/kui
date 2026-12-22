import { afterEach, expect, test } from "bun:test";
import { installs } from "../src/lib/cli";
import { cleanVisit, countVisit, isCounted, isVisitor, linkAction, readStatsChoice, subscribeCounted } from "../src/lib/visits";

const site = "https://kui.tszones.com";
const page = globalThis as unknown as Record<string, unknown>;
const before = { localStorage: page.localStorage, location: page.location, window: page.window };

afterEach(() => {
  page.location = before.location;
  page.localStorage = before.localStorage;
  page.window = before.window;
});

function storage(broken = false) {
  const values = new Map<string, string>();
  const use = <T>(run: () => T) => {
    if (broken) throw new Error("blocked");
    return run();
  };
  page.localStorage = {
    getItem: (key: string) => use(() => values.get(key) ?? null),
    setItem: (key: string, value: string) => use(() => values.set(key, value)),
    removeItem: (key: string) => use(() => values.delete(key)),
  };
  return values;
}

/** A page whose statistics script has loaded. */
function loaded() {
  const sent: string[] = [];
  page.window = { umami: { track: (name: string) => sent.push(name) } };
  return sent;
}

test("an address is sent without its parameters and hash", () => {
  const sent = cleanVisit("event", {
    url: `${site}/icons?q=my+search&icon=house&utm_source=news#top`,
    referrer: "https://news.example.test/item?id=7&user=ann#top",
  });
  expect(sent).toEqual({ url: `${site}/icons`, referrer: "https://news.example.test/item" });
});

test("a page of the site as the referrer loses its search too", () => {
  expect(cleanVisit("event", { url: "/docs", referrer: "/icons?q=secret" })).toEqual({ url: `${site}/docs`, referrer: `${site}/icons` });
});

test("typing a search is not another opened page", () => {
  const open = (url: string) => cleanVisit("event", { url: site + url });
  expect(open("/icons")).not.toBeNull();
  expect(open("/icons?q=a")).toBeNull();
  expect(open("/icons?q=ab&icon=house")).toBeNull();
  expect(open("/docs")).not.toBeNull();
  expect(open("/icons")).not.toBeNull();
});

test("an action after the back button belongs to the page that is open", () => {
  page.location = { href: `${site}/icons?q=secret` };
  expect(cleanVisit("event", { name: "copy-code", url: `${site}/docs/cli` })).toMatchObject({ name: "copy-code", url: `${site}/icons` });
});

test("an action before the script loads is sent once, with the first page", () => {
  page.window = {};
  countVisit("open-github");
  const sent = loaded();
  cleanVisit("event", { url: `${site}/docs/cli` });
  cleanVisit("event", { url: `${site}/docs/theming` });
  countVisit("copy-install");
  expect(sent).toEqual(["open-github", "copy-install"]);
});

test("a blocked script never fails or fills the page", () => {
  page.window = {};
  for (let turn = 0; turn < 50; turn++) countVisit("copy-code");
  const sent = loaded();
  cleanVisit("event", { url: `${site}/docs/installation` });
  expect(sent.length).toBeLessThan(10);
});

test("local copies, previews, and automated browsers are not visitors", () => {
  const chrome = { userAgent: "Mozilla/5.0 Chrome/140", webdriver: false };
  const host = "kui.tszones.com";
  expect(isVisitor(host, chrome)).toBe(true);
  expect(isVisitor("localhost", chrome)).toBe(false);
  expect(isVisitor("127.0.0.1", chrome)).toBe(false);
  expect(isVisitor("kui-site.example.workers.dev", chrome)).toBe(false);
  expect(isVisitor(host, { ...chrome, webdriver: true })).toBe(false);
  expect(isVisitor(host, { userAgent: "HeadlessChrome/140", webdriver: false })).toBe(false);
});

test("one address leaves a browser out and another brings it back", () => {
  const values = storage();
  let changes = 0;
  const stop = subscribeCounted(() => {
    changes += 1;
  });
  expect(isCounted()).toBe(true);
  expect(readStatsChoice(`${site}/docs?stats=off`)).toBe("off");
  expect(values.get("umami.disabled")).toBe("1");
  expect(isCounted()).toBe(false);
  expect(readStatsChoice(`${site}/icons?q=a&stats=on`)).toBe("on");
  expect(isCounted()).toBe(true);
  expect(changes).toBe(2);
  expect(readStatsChoice(`${site}/?stats=maybe`)).toBeUndefined();
  expect(readStatsChoice(`${site}/docs`)).toBeUndefined();
  stop();
});

test("blocked storage does not break the page", () => {
  storage(true);
  expect(readStatsChoice(`${site}/?stats=off`)).toBe("off");
  expect(isCounted()).toBe(true);
});

test("only links to our own repository count", () => {
  const action = (address: string) => linkAction(new URL(address));
  expect(action("https://github.com/tszones/kui")).toBe("open-github");
  expect(action("https://github.com/tszones/kui/blob/main/registry/registry.json")).toBe("open-github");
  expect(action("https://github.com/tszones/kui-other")).toBeUndefined();
  expect(action("https://github.com/lucide-icons/lucide")).toBeUndefined();
  expect(action("https://lucide.dev/tszones/kui")).toBeUndefined();
  expect(action(`${site}/docs`)).toBeUndefined();
});

test("only commands that put files into a project are install commands", () => {
  expect(installs("add button")).toBe(true);
  expect(installs("add icon/house")).toBe(true);
  expect(installs("add card --dry-run")).toBe(false);
  expect(installs("init")).toBe(false);
  expect(installs("list")).toBe(false);
});
