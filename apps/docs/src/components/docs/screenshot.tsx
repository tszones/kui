import { asMarkdown } from "fumadocs-core/server";

type Shot = { name: string; width: number; height: number };

/** Screenshots of components that cannot run on this site, by the slug of their page. The files are in `public/images`. */
export const screenshots: Record<string, Shot> = {
  window: { name: "window", width: 704, height: 432 },
};

function Pictures({ shot, alt, className }: { shot: Shot; alt: string; className?: string }) {
  return (["light", "dark"] as const).map((mode) => (
    <img
      key={mode}
      src={`/images/${shot.name}-${mode}.webp`}
      alt={alt}
      width={shot.width}
      height={shot.height}
      loading="lazy"
      decoding="async"
      className={`${mode === "light" ? "dark:hidden" : "hidden dark:block"} ${className ?? ""}`}
    />
  ));
}

/** `<Screenshot name="window-windows" alt="…" width={704} height={432} />`: `<name>-light.webp` or `<name>-dark.webp`, like the page. */
export function Screenshot({ alt, ...shot }: Shot & { alt: string }) {
  if (asMarkdown()) return <p>{`Screenshot: ${alt}`}</p>;
  return (
    <div className="not-prose my-6 flex justify-center overflow-hidden rounded-xl border bg-muted p-6 max-sm:p-3">
      <Pictures shot={shot} alt={alt} className="h-auto max-w-full rounded-lg shadow-lg" />
    </div>
  );
}

export function ScreenshotTile({ shot }: { shot: Shot }) {
  return <Pictures shot={shot} alt="" className="h-auto max-h-full w-full object-cover object-top" />;
}
