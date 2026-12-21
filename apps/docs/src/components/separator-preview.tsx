export function SeparatorPreview() {
  return (
    <div className="overflow-hidden rounded-xl border bg-background">
      <div className="border-b px-4 py-3">
        <p className="text-sm font-medium">Preview</p>
      </div>
      <div className="space-y-4 px-4 py-6 sm:px-8">
        <div className="space-y-3">
          <p className="text-sm font-medium">General</p>
          <hr className="border-border" />
          <p className="text-sm text-muted-foreground">Horizontal separator, 1px, border token.</p>
        </div>
        <div className="flex h-12 items-center gap-4">
          <span className="text-sm">Left</span>
          <span className="h-full w-px bg-border" aria-hidden="true" />
          <span className="text-sm">Right</span>
          <span className="h-6 w-px bg-border" aria-hidden="true" />
          <span className="text-sm text-muted-foreground">Vertical separator fills the row height.</span>
        </div>
      </div>
    </div>
  );
}
