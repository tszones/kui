export function Logo({ className = "size-6" }: { className?: string }) {
  return (
    <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
      <rect width="32" height="32" rx="8" className="fill-primary" />
      <path d="M11 8v16M20 8l-9 8 9 8" className="stroke-primary-foreground" strokeWidth="2.4" strokeLinecap="square" strokeLinejoin="round" fill="none" />
    </svg>
  );
}
