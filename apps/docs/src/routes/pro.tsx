import { createFileRoute, Link } from "@tanstack/react-router";
import { ArrowRight } from "lucide-react";
import { InventoryPreview } from "@/components/pro/inventory-preview";
import { SiteFooter } from "@/components/site/site-footer";
import { pageMeta, site } from "@/lib/site";

export const Route = createFileRoute("/pro")({
  head: () => pageMeta({
    title: `Inventory count – ${site.name} Pro`,
    description: "Try a mobile inventory count in your browser. Enter quantities, explain differences and get a simulated receipt with fictional stock data.",
    path: "/pro",
  }),
  component: Pro,
});

const link = "inline-flex min-h-10 items-center gap-1.5 rounded-sm text-sm font-medium hover:underline underline-offset-4";

function Pro() {
  return (
    <>
      <main className="mx-auto grid w-full max-w-300 flex-1 grid-cols-1 content-center gap-4 px-3 py-5 sm:px-6 sm:py-10 md:grid-cols-[minmax(0,1fr)_minmax(23rem,1.2fr)] md:gap-x-10 md:gap-y-8 lg:gap-x-16 lg:px-10 lg:py-14">
        <div className="mx-auto w-full max-w-[27rem] px-1 md:self-end md:px-0 lg:max-w-lg">
          <p className="text-sm font-medium text-muted-foreground">{site.name} Pro <span className="mx-1.5 text-border">/</span> Browser preview</p>
          <h1 className="mt-2 text-[clamp(2rem,4.4vw,3.5rem)] leading-[1.06] font-semibold tracking-[-0.045em]">Inventory count</h1>
          <p className="mt-3 text-[15px] leading-6 text-pretty text-muted-foreground lg:mt-4 lg:text-lg lg:leading-7">
            Count fictional stock, explain differences and get a demo receipt. Changes stay on this page.
          </p>
        </div>
        <div className="md:col-start-2 md:row-span-2 md:row-start-1 md:flex md:items-center md:rounded-3xl md:border md:bg-subtle md:p-4 lg:p-10">
          <InventoryPreview />
        </div>
        <div className="mx-auto w-full max-w-[27rem] px-1 md:px-0 lg:max-w-lg">
          <h2 className="max-md:mt-2 font-semibold tracking-tight">Quantity entry</h2>
          <p className="mt-1.5 text-sm leading-6 text-pretty text-muted-foreground lg:text-[15px]">
            Change the notebook count from 10 to 12. Type a number or tap the plus button twice. Press Enter to move to the next item. Switch to Mailroom to start with empty fields.
          </p>
          <h2 className="mt-6 font-semibold tracking-tight">From shadcn/ui to Android</h2>
          <p className="mt-1.5 text-sm leading-6 text-pretty text-muted-foreground lg:text-[15px]">
            This web demo shows the counting flow for a mobile companion to your dashboard. You provide sign-in, scanning, storage and sync with your inventory API.
          </p>
          <div className="mt-3 flex flex-wrap gap-x-6">
            <Link className={link} to="/docs/$" params={{ _splat: "shadcn-for-compose" }}>Free Android guide <ArrowRight aria-hidden="true" className="size-4" /></Link>
            <Link className={link} to="/screens">Free screens <ArrowRight aria-hidden="true" className="size-4" /></Link>
          </div>
        </div>
      </main>
      <SiteFooter />
    </>
  );
}
