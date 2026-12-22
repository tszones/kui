import { type ErrorComponentProps, Link } from "@tanstack/react-router";
import { useEffect, useState } from "react";
import { buttonLink } from "./button-link";

/** What Chromium, Firefox, and Safari say when a script of the page is gone. */
const missingScript = /dynamically imported module|importing a module script failed/i;
const storageKey = "kui-reloads";

/**
 * Safari and Firefox also report scripts they stop loading because the visitor is already leaving. The router answers
 * such an error with a reload, which would bring the visitor back to the page they just left.
 */
let leaving = false;
if (typeof window !== "undefined") {
  window.addEventListener("beforeunload", () => (leaving = true));
  window.addEventListener("pageshow", () => (leaving = false));
  window.addEventListener("vite:preloadError", (event) => {
    if (leaving) event.preventDefault();
  });
}

/**
 * A new release removes the scripts of the one before it, so a page that was open during a release cannot load the
 * next one. Loading the address again gets the new release. It takes some seconds to reach every server, so the later
 * tries wait. After the last one something else is wrong.
 */
const waits = [0, 3000, 10_000];

/** How long to wait before loading the address again, or `null` after the last try. */
function nextWait() {
  try {
    const [count, at] = (sessionStorage.getItem(storageKey) ?? "0 0").split(" ").map(Number);
    const tried = Date.now() - at < 60_000 ? count : 0;
    if (tried >= waits.length) return null;
    sessionStorage.setItem(storageKey, `${tried + 1} ${Date.now()}`);
    return waits[tried];
  } catch {
    return null;
  }
}

export function LoadError({ error }: ErrorComponentProps) {
  const stale = missingScript.test(error.message);
  const [show, setShow] = useState(!stale && !leaving);
  useEffect(() => {
    if (leaving) {
      // Still here after a while: the visitor stopped the next page from loading.
      const timer = window.setTimeout(() => setShow(true), 5000);
      return () => window.clearTimeout(timer);
    }
    const wait = stale ? nextWait() : null;
    if (wait === 0) return location.reload();
    setShow(true);
    if (wait === null) return;
    const timer = window.setTimeout(() => location.reload(), wait);
    return () => window.clearTimeout(timer);
  }, [stale]);

  if (!show) return null;
  return (
    <main className="flex flex-1 flex-col items-center justify-center px-4 py-28 text-center [grid-area:main]">
      <h1 className="text-4xl font-semibold tracking-[-0.035em]">This page did not load</h1>
      <p className="mt-3 text-muted-foreground">Check your connection and try again.</p>
      <div className="mt-8 flex gap-3">
        <button type="button" onClick={() => location.reload()} className={buttonLink()}>Try again</button>
        <Link to="/" reloadDocument className={buttonLink("outline")}>Go home</Link>
      </div>
    </main>
  );
}
