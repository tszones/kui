import tiles from "virtual:kui-example-tiles";
import type { CSSProperties } from "react";
import { cn } from "@/lib/cn";
import { screenshots, ScreenshotTile } from "./screenshot";

/** How an example looks. Compose draws it when the site is built. */
export type Picture = {
  /** In CSS pixels. These three lists are for screens at 1x, 2x, and 3x. */
  sizes: PerScale<[width: number, height: number]>;
  light: PerScale<string>;
  dark: PerScale<string>;
};
type PerScale<T> = [T, T, T];
/** In CSS pixels, with x counted from the middle of the picture. */
export type Area = [x: number, y: number, width: number, height: number];
/** A picture of a whole preview in which `control` has opened `card`, such as a menu or a dialog. */
export type OpenPicture = {
  /** How far the example is below the upper edge, or `null` in the middle. */
  top: number | null;
  /** Where `control` was clicked, and with which button, as in `MouseEvent.button`. With -1, the mouse only rested there. */
  click: [x: number, y: number, button: number];
  control: Area;
  card: Area;
  /** Whether `card` has a text field that takes the keyboard when it opens. */
  takesKeyboard: boolean;
  /** The color around the picture, in light and in dark. */
  backdrop: [light: string, dark: string];
};
/** Each picture is for previews at least `container` wide. */
export type Example = { name: string; alt: string; pictures: (Picture & { container: number; open?: OpenPicture })[] };
/** What the first example of a component opens, for example a dialog over a dimmed window, or else the example itself. */
export type Tile = Picture & { dims?: boolean };

/** The picture in light and in dark. The theme of the page decides which one is shown and downloaded. */
export function ExamplePicture({ picture, alt, className, style }: { picture: Picture; alt: string; className?: string; style?: CSSProperties }) {
  const [x1, x2, x3] = picture.sizes;
  return [
    { shown: "contents dark:hidden", files: picture.light },
    { shown: "hidden dark:contents", files: picture.dark },
  ].map(({ shown, files }) => (
    <picture key={shown} className={shown}>
      <source media="(min-resolution: 2.01dppx)" srcSet={files[2]} width={x3[0]} height={x3[1]} />
      <source media="(min-resolution: 1.01dppx)" srcSet={files[1]} width={x2[0]} height={x2[1]} />
      <img
        src={files[0]}
        alt={alt}
        width={x1[0]}
        height={x1[1]}
        loading="lazy"
        decoding="async"
        draggable={false}
        className={className}
        style={style}
      />
    </picture>
  ));
}

/** The first example of a component, by the slug of its page, scaled down to fit. */
export function ExampleTile({ slug }: { slug: string }) {
  if (screenshots[slug]) return <ScreenshotTile shot={screenshots[slug]} />;
  const picture = tiles[slug]?.pictures[0];
  if (!picture) return null;
  // The background of the picture gives way to that of the tile, which may change under the pointer.
  return (
    <ExamplePicture
      picture={picture}
      alt=""
      className={cn(
        "h-auto object-contain mix-blend-multiply dark:mix-blend-lighten",
        // As wide as the scaled picture, so that the corners of the dimmed window are round.
        picture.dims ? "max-h-[calc(100%-2rem)] w-auto max-w-[calc(100%-2rem)] rounded-lg" : "max-h-full max-w-full",
      )}
      style={picture.dims ? undefined : { width: picture.sizes[0][0] }}
    />
  );
}
