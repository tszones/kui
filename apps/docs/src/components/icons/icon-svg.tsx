/** An icon from its shapes. Always next to its name, so it says nothing to screen readers. */
export function IconSvg({ shapes, className }: { shapes: string; className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
      dangerouslySetInnerHTML={{ __html: shapes }}
    />
  );
}
