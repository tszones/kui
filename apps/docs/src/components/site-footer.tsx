import { Link } from "@tanstack/react-router";

export function SiteFooter() {
  return (
    <footer className="border-t">
      <div className="flex flex-col gap-3 px-4 py-8 text-sm text-muted-foreground md:flex-row md:items-center md:justify-between md:px-6">
        <p>Kotlin UI v0.1. Source-first Compose Multiplatform components. Not published on Maven or npm.</p>
        <nav className="flex flex-wrap gap-4" aria-label="Footer">
          <Link to="/docs" className="hover:text-foreground">
            Introduction
          </Link>
          <Link to="/docs/installation" className="hover:text-foreground">
            Installation
          </Link>
          <Link to="/docs/components/button" className="hover:text-foreground">
            Button
          </Link>
          <Link to="/docs/architecture" className="hover:text-foreground">
            Architecture
          </Link>
        </nav>
      </div>
    </footer>
  );
}
