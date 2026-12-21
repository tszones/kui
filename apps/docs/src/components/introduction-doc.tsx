import { Link } from "@tanstack/react-router";
import { DocPage, DocSection } from "@/components/doc-page";

const toc = [
  { id: "what-it-is", label: "What it is" },
  { id: "source-first", label: "Source-first" },
  { id: "v0-1", label: "What v0.1 contains" },
  { id: "not-yet", label: "What it does not" },
];

export function IntroductionDoc() {
  return (
    <DocPage
      title="Introduction"
      description="Kotlin UI is a source-first component system for Compose Multiplatform, in the spirit of shadcn/ui: you own the component source."
      toc={toc}
    >
      <DocSection id="what-it-is" title="What it is">
        <p>
          The first theme is Neutral. Components sit on Compose Runtime, Foundation, UI, and Animation, not on Material 3. Android, iOS, and desktop share <code className="font-mono">commonMain</code> unless a platform API forces a split.
        </p>
        <p>
          This website documents the current v0.1: Neutral tokens and typography, <code className="font-mono">KuiTheme</code>, <code className="font-mono">KuiText</code>, <code className="font-mono">KuiSurface</code>, <code className="font-mono">KuiButton</code>, <code className="font-mono">KuiIconButton</code>, <code className="font-mono">KuiBadge</code>, <code className="font-mono">KuiCard</code>, <code className="font-mono">KuiSeparator</code>, the Desktop Showcase, and the Bun CLI. Component previews are React renderings of the same tokens, not Kotlin output.
        </p>
      </DocSection>
      <DocSection id="source-first" title="Source-first">
        <p>
          A traditional library is a Gradle dependency. Kotlin UI copies the component into your source tree with <code className="font-mono">kui add button</code>. After that, the file is yours.
        </p>
        <p>
          <code className="font-mono">core/ui</code> is where this repository develops components. <code className="font-mono">registry/</code> is the copy the CLI installs. <code className="font-mono">bun run registry:sync</code> updates the registry from <code className="font-mono">core/ui</code>, and <code className="font-mono">bun run registry:check</code> verifies they match.
        </p>
      </DocSection>
      <DocSection id="v0-1" title="What v0.1 contains">
        <ul>
          <li>This docs site, including Light and Dark.</li>
          <li>A Neutral token model and <code className="font-mono">KuiTheme</code> providing colors, typography, radius, spacing, and motion through CompositionLocals, with Light, Dark, and System appearance.</li>
          <li><code className="font-mono">KuiTypography</code> roles with <code className="font-mono">LocalKuiTypography</code>, and <code className="font-mono">KuiText</code> with six variants (Display, Heading, Title, Body, Label, Caption).</li>
          <li><code className="font-mono">KuiSurface</code>, a themed container with background, border, and shape.</li>
          <li><code className="font-mono">KuiButton</code> with six variants, four sizes, disabled and loading states, a loading spinner, focus ring, and <code className="font-mono">KuiButtonText</code>.</li>
          <li><code className="font-mono">KuiIconButton</code> with five variants, three square sizes, disabled, loading, and required accessibility description.</li>
          <li><code className="font-mono">KuiBadge</code> with four non-interactive variants.</li>
          <li><code className="font-mono">KuiCard</code> with Header, Title, Description, Content, and Footer subcomponents, and <code className="font-mono">KuiSeparator</code> with horizontal and vertical orientations.</li>
          <li>A Compose Desktop Showcase, run with <code className="font-mono">./gradlew :apps:showcase:run</code>.</li>
          <li>A registry index for <code className="font-mono">theme</code>, <code className="font-mono">button</code>, <code className="font-mono">text</code>, <code className="font-mono">surface</code>, <code className="font-mono">icon-button</code>, <code className="font-mono">badge</code>, <code className="font-mono">card</code>, and <code className="font-mono">separator</code>, synced from <code className="font-mono">core/ui</code> by <code className="font-mono">tooling/sync-registry.ts</code>.</li>
          <li>A Bun CLI with real <code className="font-mono">init</code>, <code className="font-mono">add</code> (recursive registry dependencies, <code className="font-mono">--dry-run</code>, conflict protection), and <code className="font-mono">list</code>.</li>
          <li>A Gradle wrapper and version catalog that sync and compile in this repository. The JVM tests pass; Android and iOS targets compile but have not been run on a device or simulator.</li>
        </ul>
        <p>
          Continue with <Link to="/docs/installation">Installation</Link>, <Link to="/docs/theming">Design tokens</Link>, or <Link to="/docs/components/button">Button</Link>, <Link to="/docs/components/icon-button">IconButton</Link>, <Link to="/docs/components/badge">Badge</Link>, <Link to="/docs/components/card">Card</Link>, and <Link to="/docs/components/separator">Separator</Link>.
        </p>
      </DocSection>
      <DocSection id="not-yet" title="What it does not">
        <ul>
          <li>No published Maven artifact and no published npm package.</li>
          <li>No Android or iOS device or simulator run; those targets are compile-verified only.</li>
          <li>No claim that a larger component set already exists. Phase 5 Wave 1 components are listed above; later waves are not included.</li>
          <li>No live Kotlin rendering in this site; previews are React.</li>
        </ul>
      </DocSection>
    </DocPage>
  );
}
