import { site } from "./site";

/** The only things counted besides opened pages. Just the name is sent, never what was copied. */
export type VisitAction = "copy-install" | "copy-code" | "open-github";

type Payload = { name?: string; url?: string; referrer?: string };

declare global {
  interface Window {
    umami?: { track: (name: string) => unknown };
    cleanVisit?: typeof cleanVisit;
  }
}

/** Umami's own switch: its script reads this key before everything it sends. */
const offKey = "umami.disabled";
const siteHost = new URL(site.url).hostname;
const repo = new URL(site.repo);
const listeners = new Set<() => void>();
let waiting: VisitAction[] = [];
let lastPage = "";

export function isCounted() {
  try {
    return !localStorage.getItem(offKey);
  } catch {
    return true;
  }
}

function setCounted(counted: boolean) {
  try {
    if (counted) localStorage.removeItem(offKey);
    else localStorage.setItem(offKey, "1");
  } catch {
    // Without storage the choice cannot be kept.
  }
  for (const listener of listeners) listener();
}

export function subscribeCounted(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

/** `?stats=off` on any page leaves this browser out, `?stats=on` undoes it. */
export function readStatsChoice(address: string) {
  const choice = new URL(address).searchParams.get("stats");
  if (choice !== "off" && choice !== "on") return undefined;
  setCounted(choice === "on");
  return choice;
}

/** Local copies, previews, and automated browsers are ours, not visitors. */
export function isVisitor(host = location.hostname, browser: Pick<Navigator, "userAgent" | "webdriver"> = navigator) {
  return host === siteHost && !browser.webdriver && !/headless/i.test(browser.userAgent);
}

export function countVisit(action: VisitAction) {
  if (typeof window === "undefined") return;
  if (window.umami) window.umami.track(action);
  // The script loads after the page. A blocked one never empties this list.
  else if (waiting.length < 9) waiting.push(action);
}

/** An address without its parameters and hash, which can hold a search. */
function plainAddress(address: string) {
  const url = new URL(address, site.url);
  url.search = "";
  url.hash = "";
  return url.href;
}

/** Umami hands over everything it is about to send, see `data-before-send`. */
export function cleanVisit(_type: string, payload: Payload) {
  // Umami does not notice the back button, so its address can be the page before.
  const url = plainAddress(payload.name ? location.href : (payload.url ?? "/"));
  if (!payload.name) {
    // Searching the icons rewrites the address, which is not another page.
    if (url === lastPage) return null;
    lastPage = url;
  }
  const early = waiting;
  waiting = [];
  for (const action of early) window.umami?.track(action);
  return { ...payload, url, referrer: payload.referrer && plainAddress(payload.referrer) };
}

export function linkAction({ hostname, pathname }: Pick<URL, "hostname" | "pathname">): VisitAction | undefined {
  return hostname === repo.hostname && `${pathname}/`.startsWith(`${repo.pathname}/`) ? "open-github" : undefined;
}

function countLink(event: MouseEvent) {
  if (event.type === "auxclick" && event.button !== 1) return;
  const link = (event.target as Element | null)?.closest?.<HTMLAnchorElement>("a[href]");
  const action = link && linkAction(link);
  if (action) countVisit(action);
}

function loadScript() {
  const script = document.createElement("script");
  script.async = true;
  script.src = "https://umami.tszones.com/script.js";
  script.dataset.websiteId = "4841386a-2006-4a2b-9f4e-f2b51f116675";
  script.dataset.beforeSend = "cleanVisit";
  script.dataset.excludeHash = "true";
  document.head.append(script);
}

let started = false;

/** Counts visitors of the real site. The page is complete before the script is asked for, so it cannot hold anything up. */
export function startVisits() {
  if (started || !import.meta.env.PROD || !isVisitor() || !isCounted()) return;
  started = true;
  window.cleanVisit = cleanVisit;
  document.addEventListener("click", countLink, true);
  document.addEventListener("auxclick", countLink, true);
  if (document.readyState === "complete") loadScript();
  else window.addEventListener("load", loadScript, { once: true });
}
