/**
 * The first Tab stop of a docs page: it jumps past the header to `#nd-page` and is out of sight until it has focus.
 * `SiteShell` renders it before the header. Fumadocs draws one of its own inside the docs layout, later in the page;
 * `styles/app.css` hides that one.
 */
export function SkipLink() {
  return (
    <nav aria-label="Skip links">
      <a
        href="#nd-page"
        className="fixed top-2 start-2 z-50 inline-flex items-center justify-center rounded-lg border bg-fd-secondary px-3 py-2 text-sm font-medium text-fd-secondary-foreground shadow-lg transition-colors duration-100 hover:bg-fd-accent hover:text-fd-accent-foreground focus-visible:ring-2 focus-visible:ring-fd-ring focus-visible:outline-hidden not-focus-visible:sr-only"
      >
        Skip to Content
      </a>
    </nav>
  );
}
