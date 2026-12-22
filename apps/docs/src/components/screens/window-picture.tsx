import type windows from "virtual:kui-screens";

type Window = (typeof windows)[string]["phone"];

/** The theme of the page decides which one is shown and downloaded. */
export function WindowPicture({ window, alt, className }: { window: Window; alt: string; className?: string }) {
  return [
    { shown: "contents dark:hidden", file: window.light },
    { shown: "hidden dark:contents", file: window.dark },
  ].map(({ shown, file }) => (
    <span key={shown} className={shown}>
      <img src={file} alt={alt} width={window.width} height={window.height} loading="lazy" decoding="async" draggable={false} className={className} />
    </span>
  ));
}
