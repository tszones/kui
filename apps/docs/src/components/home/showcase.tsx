import { site } from "@/lib/site";

/**
 * Unretouched 2x captures of `apps/showcase`, cropped to its "Example forms" section; phones get the first form only,
 * so its text stays readable. How to retake them: README.md in `apps/docs`.
 */
export function Showcase() {
  return (
    <div className="grid gap-4 md:gap-5 xl:grid-cols-2">
      {(["light", "dark"] as const).map((mode) => (
        <figure key={mode} className={`${mode} overflow-hidden rounded-2xl border border-border bg-background`}>
          <figcaption className="flex h-10 items-center justify-center border-b border-border bg-subtle text-xs text-muted-foreground">
            {site.name} Showcase
          </figcaption>
          <picture>
            <source media="(width < 40rem)" srcSet={`/images/showcase-${mode}-narrow.webp`} width={428} height={401} />
            <img
              src={`/images/showcase-${mode}.webp`}
              alt={`Sign in and preferences forms rendered by Compose for Desktop in the ${mode} theme`}
              width={832}
              height={479}
              loading="lazy"
              decoding="async"
              className="h-auto w-full"
            />
          </picture>
        </figure>
      ))}
    </div>
  );
}
