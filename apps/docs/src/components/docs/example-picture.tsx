import tiles from "virtual:kui-example-tiles";
import type { CSSProperties } from "react";

/** How an example looks in previews at least `container` wide. Compose draws it when the site is built. */
export type Picture = {
  container: number;
  /** In CSS pixels. These three lists are for screens at 1x, 2x, and 3x. */
  sizes: PerScale<[width: number, height: number]>;
  light: PerScale<string>;
  dark: PerScale<string>;
};
type PerScale<T> = [T, T, T];
export type Example = { name: string; alt: string; pictures: Picture[] };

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
  const tile = tiles[slug];
  if (!tile) return null;
  const picture = tile.pictures[0]!;
  // The background of the picture gives way to that of the tile, which may change under the pointer.
  return (
    <ExamplePicture
      picture={picture}
      alt=""
      className="h-auto max-h-full max-w-full object-contain mix-blend-multiply dark:mix-blend-lighten"
      style={{ width: picture.sizes[0][0] }}
    />
  );
}
