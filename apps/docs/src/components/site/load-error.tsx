import { type ErrorComponentProps, Link } from "@tanstack/react-router";
import { useEffect, useState } from "react";
import { buttonLink } from "./button-link";

/** What Chromium, Firefox, and Safari say when a script of the page is gone. */
const missingScript = /dynamically imported module|importing a module script failed/i;
const storageKey = "kui-reloaded";

/**
 * A new release removes the scripts of the one before it, so a page that was open during a release cannot load the
 * next one. Loading the address again gets the new release. Twice in a minute means that is not the reason.
 */
function reloadOnce() {
  try {
    if (Date.now() - Number(sessionStorage.getItem(storageKey)) < 60_000) return false;
    sessionStorage.setItem(storageKey, String(Date.now()));
  } catch {
    return false;
  }
  location.reload();
  return true;
}

export function LoadError({ error }: ErrorComponentProps) {
  const stale = missingScript.test(error.message);
  const [show, setShow] = useState(!stale);
  useEffect(() => {
    if (stale && !reloadOnce()) setShow(true);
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
