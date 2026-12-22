/** Unretouched captures of `./gradlew :apps:showcase:run`. How to retake them: docs/artifacts/verification.md. */
export function Showcase() {
  return (
    <div className="grid gap-4 md:grid-cols-2 md:gap-5">
      {(["light", "dark"] as const).map((mode) => (
        <figure key={mode} className={`${mode} overflow-hidden rounded-2xl border border-border bg-background`}>
          <figcaption className="flex h-10 items-center justify-center border-b border-border bg-subtle text-xs text-muted-foreground">
            Kotlin UI Showcase
          </figcaption>
          <img
            src={`/images/showcase-${mode}.webp`}
            alt={`Buttons, icon buttons, and badges rendered by Compose for Desktop in the ${mode} theme`}
            width={720}
            height={573}
            loading="lazy"
            decoding="async"
            className="w-full"
          />
        </figure>
      ))}
    </div>
  );
}
