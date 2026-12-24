import { createFileRoute, Link } from "@tanstack/react-router";
import { type ReactNode, useSyncExternalStore } from "react";
import { SiteFooter } from "@/components/site/site-footer";
import { pageMeta, site } from "@/lib/site";
import { isCounted, subscribeCounted } from "@/lib/visits";

export const Route = createFileRoute("/privacy/")({
  head: () =>
    pageMeta({
      title: `Privacy – ${site.name}`,
      description: `What ${site.url.slice("https://".length)} records about visits, what it does not, where it is kept, and how to be left out.`,
      path: "/privacy",
    }),
  component: Privacy,
});

const link = "rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current";

/** Links and not buttons, because the choice is an address that works on every page. */
function Choice() {
  const counted = useSyncExternalStore<boolean | undefined>(subscribeCounted, isCounted, () => undefined);
  return (
    <p role="status" className="min-h-7 font-medium text-foreground">
      {counted === undefined ? null : counted ? (
        <>This browser is counted. <a href="/privacy?stats=off" className={link}>Stop counting it</a></>
      ) : (
        <>This browser is not counted. <a href="/privacy?stats=on" className={link}>Count it again</a></>
      )}
    </p>
  );
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="mt-10">
      <h2 className="text-xl font-semibold tracking-tight text-foreground">{title}</h2>
      <div className="mt-3 space-y-3">{children}</div>
    </section>
  );
}

function Privacy() {
  return (
    <>
      <main className="mx-auto w-full max-w-332 flex-1 px-4 pt-10 pb-20 md:px-6 md:pt-14 lg:px-10">
        <div className="max-w-2xl text-base leading-7 text-pretty text-muted-foreground">
          <h1 className="text-3xl font-semibold tracking-[-0.035em] text-foreground md:text-[2.75rem] md:leading-tight">Privacy</h1>
          <p className="mt-3">This site counts visits, to see which pages and commands are used. It sets no cookies.</p>
          <p>The {site.name} app for Android has its own policy: <Link to="/privacy/app" className={link}>Kui app privacy policy</Link>. It collects no data at all.</p>

          <Section title="What is recorded">
            <p>For each page you open: its address and title, the page you came from, the time, and your country, browser, operating system, device type, screen size, and language.</p>
            <p>Three actions, by name only: copying an install command with its button, copying other code with its button, and opening the {site.name} repository on GitHub.</p>
          </Section>

          <Section title="What is not">
            <p>Your IP address, what you search for, and what you copy. Everything after the <code className="font-mono text-[0.9em] whitespace-nowrap">?</code> or <code className="font-mono text-[0.9em] whitespace-nowrap">#</code> of an address is removed in your browser before it is sent. To tell visitors apart, the server turns the IP address and browser details into an anonymous number and stores only that number.</p>
          </Section>

          <Section title="Where it is kept">
            <p>In our own copy of <a href="https://umami.is" className={link}>Umami</a>, at umami.tszones.com. It is not deleted automatically at present.</p>
            <p>Cloudflare delivers this site, so it handles your IP address. It also measures visits and page speed without cookies, and keeps request logs, which can hold full addresses, for up to 7 days.</p>
          </Section>

          <Section title="How to be left out">
            <p>Add <code className="font-mono text-[0.9em] whitespace-nowrap">?stats=off</code> to the address of any page and open it once. This is remembered in this browser until you clear its data for this site. <code className="font-mono text-[0.9em] whitespace-nowrap">?stats=on</code> undoes it. What Cloudflare measures is not affected.</p>
            <Choice />
          </Section>
        </div>
      </main>
      <SiteFooter />
    </>
  );
}
