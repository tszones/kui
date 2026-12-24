import { createFileRoute, notFound } from "@tanstack/react-router";
import { ScreenPreview } from "@/components/screens/screen-preview";
import { ScreenSource } from "@/components/screens/screen-source";
import { Kui } from "@/components/docs/cli-setup";
import { NotFound } from "@/components/site/not-found";
import { SiteFooter } from "@/components/site/site-footer";
import { screens } from "@/lib/registry";
import { notFoundTitle, pageMeta, site } from "@/lib/site";

const find = (name: string) => screens.find((screen) => screen.name === name);

/** The registry description stays short for the cards; the meta description adds what the screen is for. */
const seoTails: Record<string, string> = {
  "chat-01": "A whole chat screen in Kotlin for Compose Multiplatform mobile apps, copied into your project.",
  "dashboard-01": "A whole dashboard screen for Compose Multiplatform mobile apps, copied into your project as Kotlin source.",
  "empty-01": "A whole empty-state screen for Compose Multiplatform mobile apps, copied into your project as Kotlin source.",
  "error-01": "A whole error screen for Compose Multiplatform mobile apps, copied into your project as Kotlin source.",
  "login-01": "A complete mobile sign-in screen for Compose Multiplatform, copied into your project as Kotlin source.",
  "onboarding-01": "A whole mobile onboarding screen for Compose Multiplatform, copied into your project.",
  "orders-01": "A mobile list and detail screen for Compose Multiplatform, copied into your project.",
  "paywall-01": "A whole mobile paywall screen for Compose Multiplatform, copied into your project.",
  "profile-01": "A complete mobile profile screen for Compose Multiplatform, copied into your project as Kotlin source.",
  "settings-01": "A whole mobile settings screen for Compose Multiplatform, copied into your project.",
  "signup-01": "A mobile sign-up screen for Compose Multiplatform, copied into your project.",
};

export const Route = createFileRoute("/screens/$name")({
  loader: ({ params }) => {
    if (!find(params.name)) throw notFound();
  },
  head: ({ params }) => {
    const screen = find(params.name);
    if (!screen) return { meta: [{ title: notFoundTitle }] };
    return pageMeta({ title: `${screen.title} – ${site.name}`, description: `${screen.description} ${seoTails[screen.name] ?? `A whole ${screen.title} mobile screen for Compose Multiplatform.`}`, path: `/screens/${screen.name}` });
  },
  notFoundComponent: NotFound,
  component: Screen,
});

function Screen() {
  const { name } = Route.useParams();
  const screen = find(name)!;
  return (
    <>
      <main className="mx-auto w-full max-w-332 flex-1 px-4 pb-20 md:px-6 lg:px-10">
        <div className="flex flex-wrap items-end justify-between gap-x-10 gap-y-5 pt-10 pb-6 md:pt-14">
          <div>
            <h1 className="text-3xl font-semibold tracking-[-0.035em]">{screen.title}</h1>
            <p className="mt-2 max-w-2xl text-base leading-7 text-pretty text-muted-foreground">{screen.description}</p>
          </div>
          <Kui className="my-0 max-w-full">{`add ${name}`}</Kui>
        </div>
        <ScreenPreview key={name} name={name} title={screen.title} />
        <h2 className="mt-12 mb-4 text-xl font-semibold tracking-tight">Source</h2>
        <ScreenSource key={name} files={screen.files} />
        <p className="mt-4 text-sm leading-6 text-muted-foreground">
          <a href="/docs/screens" className="rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current">
            How to connect a screen to your data
          </a>
        </p>
      </main>
      <SiteFooter />
    </>
  );
}
