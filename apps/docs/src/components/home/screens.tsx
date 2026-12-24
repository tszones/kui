import { useState } from "react";
import { cn } from "@/lib/cn";
import { site } from "@/lib/site";

type Appearance = "light" | "dark";

function Desktop({ mode, alt }: { mode: Appearance; alt: string }) {
  return (
    <picture>
      <source media="(width < 40rem)" srcSet={`/images/showcase-${mode}-narrow.webp`} width={428} height={415} />
      <img src={`/images/showcase-${mode}.webp`} alt={alt} width={862} height={496} loading="lazy" decoding="async" className="block h-auto w-full" />
    </picture>
  );
}

function Phone({ mode, alt }: { mode: Appearance; alt: string }) {
  return <img src={`/images/android-settings-${mode}.webp`} alt={alt} width={360} height={800} loading="lazy" decoding="async" className="block h-auto w-full" />;
}

/** Light underneath, dark clipped over it, and an invisible range input on top that moves the edge. */
function Wipe({ Shot, alt, split, onSplit, label, className }: {
  Shot: typeof Desktop;
  alt: string;
  split: number;
  onSplit: (value: number) => void;
  label: string;
  className?: string;
}) {
  return (
    <div className={cn("relative isolate overflow-hidden has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-muted-foreground", className)}>
      <Shot mode="light" alt={alt} />
      <div className="absolute inset-0" style={{ clipPath: `inset(0 0 0 ${split}%)` }}>
        <Shot mode="dark" alt="" />
      </div>
      <div aria-hidden="true" className="pointer-events-none absolute inset-0" style={{ transform: `translateX(${split}%)` }}>
        <span className="absolute inset-y-0 left-0 w-px bg-[#71717A]" />
        <span className="absolute top-1/2 left-0 flex size-8 -translate-1/2 items-center justify-center gap-1 rounded-full border border-[#71717A] bg-[#18181B] text-[#FAFAFA]">
          <span className="h-3 w-px bg-current" />
          <span className="h-3 w-px bg-current" />
        </span>
      </div>
      <input
        type="range"
        aria-label={label}
        aria-valuetext={`${split}% light`}
        min={0}
        max={100}
        value={split}
        onChange={(event) => onSplit(event.target.valueAsNumber)}
        className="absolute inset-0 size-full cursor-ew-resize touch-pan-y opacity-0"
      />
    </div>
  );
}

/**
 * Unretouched captures of the Android and desktop Showcase apps. One value moves both dividers.
 * On wide screens the two columns are sized so that both frames are equally tall.
 * Narrow screens get the first desktop form only, so its text stays readable. How to retake them: README.md in `apps/docs`.
 */
export function Screens() {
  const [split, setSplit] = useState(50);
  return (
    <div className="grid items-end gap-6 md:grid-cols-[minmax(0,1fr)_minmax(0,17rem)] md:gap-8 lg:gap-12 xl:grid-cols-[minmax(0,930fr)_minmax(0,270fr)]">
      <figure className="overflow-hidden rounded-xl border">
        <figcaption className="flex h-10 items-center justify-center border-b bg-subtle text-xs text-muted-foreground">{site.name} Showcase</figcaption>
        <Wipe
          Shot={Desktop}
          alt="Sign in and preferences forms rendered by Compose for Desktop as an extra, light on the left and dark on the right"
          label="Light and dark on desktop"
          split={split}
          onSplit={setSplit}
        />
      </figure>
      <div className="mx-auto w-full max-w-72 rounded-[2.5rem] border bg-subtle p-2 md:max-w-none">
        <Wipe
          Shot={Phone}
          alt="A settings screen on Android with inputs, switches, and a radio group, light on the left and dark on the right"
          label="Light and dark on Android"
          split={split}
          onSplit={setSplit}
          className="rounded-[2rem]"
        />
      </div>
    </div>
  );
}
