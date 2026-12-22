import { Link } from "@tanstack/react-router";
import { buttonLink } from "./button-link";

export function NotFound() {
  return (
    <main className="flex flex-1 flex-col items-center justify-center px-4 py-28 text-center [grid-column:1/-1]">
      <p className="font-mono text-sm text-muted-foreground">404</p>
      <h1 className="mt-3 text-4xl font-semibold tracking-[-0.035em]">Page not found</h1>
      <p className="mt-3 text-muted-foreground">It may have moved, or the address has a typo.</p>
      <div className="mt-8 flex gap-3">
        <Link to="/docs/$" params={{ _splat: "" }} className={buttonLink()}>Read the docs</Link>
        <Link to="/" className={buttonLink("outline")}>Go home</Link>
      </div>
    </main>
  );
}
