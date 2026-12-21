import type { ReactNode } from "react";

export function DocPage({
  title,
  description,
  toc,
  children,
}: {
  title: string;
  description: string;
  toc: Array<{ id: string; label: string }>;
  children: ReactNode;
}) {
  return (
    <div className="mx-auto flex w-full max-w-6xl gap-10 px-4 py-10 md:px-8">
      <article className="min-w-0 max-w-3xl flex-1">
        <h1 className="text-3xl font-bold tracking-tight">{title}</h1>
        <p className="mt-3 text-base leading-7 text-muted-foreground md:text-lg">{description}</p>
        <div className="mt-10 space-y-12">{children}</div>
      </article>
      <aside className="hidden w-40 shrink-0 xl:block">
        <nav aria-label="On this page" className="sticky top-20 text-sm">
          <p className="font-medium text-foreground">On this page</p>
          <ul className="mt-3 space-y-2 text-muted-foreground">
            {toc.map((item) => (
              <li key={item.id}>
                <a href={`#${item.id}`} className="hover:text-foreground">
                  {item.label}
                </a>
              </li>
            ))}
          </ul>
        </nav>
      </aside>
    </div>
  );
}

export function DocSection({
  id,
  title,
  children,
}: {
  id: string;
  title: string;
  children: ReactNode;
}) {
  return (
    <section id={id} className="scroll-mt-20">
      <h2 className="text-2xl font-semibold tracking-tight">{title}</h2>
      <div className="mt-4 space-y-4 text-[15px] leading-7 [&_a]:font-medium [&_a]:underline [&_a]:underline-offset-4 [&_li]:leading-7 [&_ol]:list-decimal [&_ol]:space-y-2 [&_ol]:pl-5 [&_ul]:list-disc [&_ul]:space-y-2 [&_ul]:pl-5">
        {children}
      </div>
    </section>
  );
}
