import { createFileRoute, Link } from "@tanstack/react-router";
import { type ReactNode } from "react";
import { SiteFooter } from "@/components/site/site-footer";
import { pageMeta, site } from "@/lib/site";

export const Route = createFileRoute("/privacy/app")({
  head: () =>
    pageMeta({
      title: `Privacy policy for the Kui app – ${site.name}`,
      description: "The Kui app for Android collects no personal data, makes no network requests, and asks for no permissions.",
      path: "/privacy/app",
    }),
  component: AppPrivacy,
});

const link = "rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current";
const code = "font-mono text-[0.9em] whitespace-nowrap";

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="mt-10">
      <h2 className="text-xl font-semibold tracking-tight text-foreground">{title}</h2>
      <div className="mt-3 space-y-3">{children}</div>
    </section>
  );
}

/** The policy for the Android app on Google Play. The site has its own policy at `/privacy`. */
function AppPrivacy() {
  return (
    <>
      <main className="mx-auto w-full max-w-332 flex-1 px-4 pt-10 pb-20 md:px-6 md:pt-14 lg:px-10">
        <div className="max-w-2xl text-base leading-7 text-pretty text-muted-foreground">
          <h1 className="text-3xl font-semibold tracking-[-0.035em] text-foreground md:text-[2.75rem] md:leading-tight">Kui app privacy policy</h1>
          <p className="mt-3">
            This policy applies to the <strong className="font-medium text-foreground">{site.name} app for Android</strong>, package name{" "}
            <code className={code}>com.tszones.kui</code>, as distributed on Google Play. It does not cover the website or the CLI; what the site records is described in the{" "}
            <Link to="/privacy" className={link}>site privacy policy</Link>.
          </p>
          <p className="mt-2 text-sm">Effective date: December 24, 2026</p>

          <Section title="Summary">
            <p>The Kui app is a local showcase of UI components. It does not collect, transmit, or share personal data, and it has no account or sign-in.</p>
          </Section>

          <Section title="Data we collect">
            <p>None. The app has no analytics, crash reporting, advertising, or other third-party SDKs. It makes no network requests and declares no internet permission.</p>
            <p>The Sign in and Members pages are demonstrations. What you type there stays in the app's memory on your device, is never sent anywhere, and is gone when the app closes or is uninstalled.</p>
          </Section>

          <Section title="Stored on your device">
            <p>The app keeps one thing: the appearance you choose (Light, Dark, or System). It is stored in the app's private storage, is not included in Android backups, is never transmitted, and is removed when you uninstall the app.</p>
          </Section>

          <Section title="Permissions">
            <p>The app asks for no Android permissions. It does not request the internet, location, storage, camera, contacts, or any other permission. AndroidX adds one app-internal, signature-level permission, <code className={code}>com.tszones.kui.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION</code>, to protect the app's own broadcast receivers; it grants access to no personal data.</p>
          </Section>

          <Section title="Sharing">
            <p>Nothing is shared, because nothing is collected. The app contains no advertising or tracking partners.</p>
          </Section>

          <Section title="Children">
            <p>The app is suitable for all ages and collects no data from anyone, including children.</p>
          </Section>

          <Section title="Changes to this policy">
            <p>If a future version of the app changes any of the above, this page will be updated before that version is released, with a new effective date.</p>
          </Section>

          <Section title="Contact">
            <p>Questions about this policy or the app: <a href="mailto:support@tszones.com" className={link}>support@tszones.com</a>.</p>
          </Section>
        </div>
      </main>
      <SiteFooter />
    </>
  );
}
