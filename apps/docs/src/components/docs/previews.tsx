import { Archive, Bell, Copy, Ellipsis, Pencil, Plus, Search, Trash2 } from "lucide-react";
import type { ReactNode } from "react";
import {
  KuiBadge,
  KuiButton,
  KuiCard,
  KuiCardContent,
  KuiCardDescription,
  KuiCardFooter,
  KuiCardHeader,
  KuiCardTitle,
  KuiIconButton,
  KuiSeparator,
  KuiSurface,
  KuiText,
} from "@/components/kui";

function Row({ children }: { children: ReactNode }) {
  return <div className="flex flex-wrap items-center justify-center gap-3">{children}</div>;
}

function ProjectCard() {
  return (
    <KuiCard className="max-w-90">
      <KuiCardHeader>
        <KuiCardTitle>Create project</KuiCardTitle>
        <KuiCardDescription>Pick a name and a region. You can change both later.</KuiCardDescription>
      </KuiCardHeader>
      <KuiCardContent>
        <KuiText>New projects start on the Neutral theme.</KuiText>
      </KuiCardContent>
      <KuiSeparator />
      <KuiCardFooter>
        <KuiButton variant="outline" size="small">Cancel</KuiButton>
        <KuiButton size="small">Create</KuiButton>
      </KuiCardFooter>
    </KuiCard>
  );
}

/** Used by `<ComponentPreview name="…">` in MDX. */
export const previews: Record<string, () => ReactNode> = {
  badge: () => (
    <Row>
      <KuiBadge>New</KuiBadge>
      <KuiBadge variant="secondary">Draft</KuiBadge>
      <KuiBadge variant="outline">v2.4</KuiBadge>
      <KuiBadge variant="destructive">Failed</KuiBadge>
    </Row>
  ),
  "badge-variants": () => (
    <Row>
      <KuiBadge>Default</KuiBadge>
      <KuiBadge variant="secondary">Secondary</KuiBadge>
      <KuiBadge variant="outline">Outline</KuiBadge>
      <KuiBadge variant="destructive">Destructive</KuiBadge>
    </Row>
  ),
  "badge-with-text": () => (
    <div className="flex items-center gap-2">
      <KuiText variant="label">Production</KuiText>
      <KuiBadge variant="secondary">Healthy</KuiBadge>
    </div>
  ),

  button: () => (
    <Row>
      <KuiButton>Save changes</KuiButton>
      <KuiButton variant="outline">Cancel</KuiButton>
    </Row>
  ),
  "button-variants": () => (
    <Row>
      <KuiButton>Default</KuiButton>
      <KuiButton variant="secondary">Secondary</KuiButton>
      <KuiButton variant="outline">Outline</KuiButton>
      <KuiButton variant="ghost">Ghost</KuiButton>
      <KuiButton variant="destructive">Destructive</KuiButton>
      <KuiButton variant="link">Link</KuiButton>
    </Row>
  ),
  "button-sizes": () => (
    <Row>
      <KuiButton size="small">Small</KuiButton>
      <KuiButton>Medium</KuiButton>
      <KuiButton size="large">Large</KuiButton>
      <KuiButton size="icon" aria-label="Add">+</KuiButton>
    </Row>
  ),
  "button-states": () => (
    <Row>
      <KuiButton disabled>Disabled</KuiButton>
      <KuiButton loading>Saving</KuiButton>
      <KuiButton variant="outline" loading>Loading</KuiButton>
    </Row>
  ),

  card: () => <ProjectCard />,
  "card-header-only": () => (
    <KuiCard className="max-w-90">
      <KuiCardHeader>
        <KuiCardTitle>Weekly digest</KuiCardTitle>
        <KuiCardDescription>Sent every Monday at 09:00.</KuiCardDescription>
      </KuiCardHeader>
    </KuiCard>
  ),
  "card-badge": () => (
    <KuiCard className="max-w-90">
      <div className="flex items-start justify-between gap-3">
        <KuiCardHeader>
          <KuiCardTitle>Release 2.4</KuiCardTitle>
          <KuiCardDescription>Ready to roll out to everyone.</KuiCardDescription>
        </KuiCardHeader>
        <KuiBadge variant="secondary">Staged</KuiBadge>
      </div>
      <KuiCardFooter>
        <KuiButton size="small">Promote</KuiButton>
      </KuiCardFooter>
    </KuiCard>
  ),

  "icon-button": () => (
    <Row>
      <KuiIconButton label="Add"><Plus /></KuiIconButton>
      <KuiIconButton label="Search" variant="outline"><Search /></KuiIconButton>
      <KuiIconButton label="More" variant="ghost"><Ellipsis /></KuiIconButton>
    </Row>
  ),
  "icon-button-variants": () => (
    <Row>
      <KuiIconButton label="Add"><Plus /></KuiIconButton>
      <KuiIconButton label="Copy" variant="secondary"><Copy /></KuiIconButton>
      <KuiIconButton label="Edit" variant="outline"><Pencil /></KuiIconButton>
      <KuiIconButton label="Notifications" variant="ghost"><Bell /></KuiIconButton>
      <KuiIconButton label="Delete" variant="destructive"><Trash2 /></KuiIconButton>
    </Row>
  ),
  "icon-button-sizes": () => (
    <Row>
      <KuiIconButton label="Archive, small" variant="outline" size="small"><Archive /></KuiIconButton>
      <KuiIconButton label="Archive, medium" variant="outline"><Archive /></KuiIconButton>
      <KuiIconButton label="Archive, large" variant="outline" size="large"><Archive /></KuiIconButton>
    </Row>
  ),
  "icon-button-states": () => (
    <Row>
      <KuiIconButton label="Add" disabled><Plus /></KuiIconButton>
      <KuiIconButton label="Syncing" loading />
      <KuiIconButton label="Syncing" variant="outline" loading />
    </Row>
  ),

  separator: () => (
    <div className="flex w-full max-w-80 flex-col gap-3">
      <KuiText variant="label">Kotlin UI</KuiText>
      <KuiSeparator />
      <div className="flex h-5 items-center gap-3">
        <KuiText muted>Docs</KuiText>
        <KuiSeparator orientation="vertical" />
        <KuiText muted>Source</KuiText>
        <KuiSeparator orientation="vertical" />
        <KuiText muted>Releases</KuiText>
      </div>
    </div>
  ),
  "separator-horizontal": () => (
    <div className="flex w-full max-w-80 flex-col gap-3">
      <KuiText>Profile</KuiText>
      <KuiSeparator />
      <KuiText>Billing</KuiText>
      <KuiSeparator />
      <KuiText>Members</KuiText>
    </div>
  ),
  "separator-vertical": () => (
    <div className="flex h-5 items-center gap-3">
      <KuiText>Edit</KuiText>
      <KuiSeparator orientation="vertical" />
      <KuiText>Duplicate</KuiText>
      <KuiSeparator orientation="vertical" />
      <KuiText>Archive</KuiText>
    </div>
  ),

  surface: () => (
    <KuiSurface className="max-w-80 p-4">
      <KuiText variant="label">Storage</KuiText>
      <KuiText muted>Backups run nightly and are kept for 30 days.</KuiText>
    </KuiSurface>
  ),
  "surface-styles": () => (
    <div className="grid w-full max-w-120 grid-cols-3 gap-3">
      <KuiSurface className="p-4 text-center"><KuiText variant="caption">Default</KuiText></KuiSurface>
      <KuiSurface className="border-transparent bg-muted p-4 text-center"><KuiText variant="caption">Muted</KuiText></KuiSurface>
      <KuiSurface className="rounded-kui-sm bg-transparent p-4 text-center"><KuiText variant="caption">Outlined</KuiText></KuiSurface>
    </div>
  ),

  text: () => (
    <div className="flex w-full max-w-90 flex-col gap-1">
      <KuiText variant="heading">Release notes</KuiText>
      <KuiText>Faster cold starts and a calmer settings screen.</KuiText>
      <KuiText variant="caption" muted className="mt-2">Updated today</KuiText>
    </div>
  ),
  "text-variants": () => (
    <div className="flex flex-col gap-3">
      <KuiText variant="display">Display</KuiText>
      <KuiText variant="heading">Heading</KuiText>
      <KuiText variant="title">Title</KuiText>
      <KuiText>Body</KuiText>
      <KuiText variant="label">Label</KuiText>
      <KuiText variant="caption">Caption</KuiText>
    </div>
  ),
  "text-overflow": () => (
    <KuiText className="w-full max-w-60 truncate">A long title that stays on a single line</KuiText>
  ),
};

/** Tiles on `/docs/components`, keyed by page slug. A page without one shows its main preview. */
export const thumbnails: Record<string, () => ReactNode> = {
  badge: () => (
    <Row>
      <KuiBadge>New</KuiBadge>
      <KuiBadge variant="secondary">Draft</KuiBadge>
      <KuiBadge variant="outline">v2.4</KuiBadge>
    </Row>
  ),
  button: () => (
    <Row>
      <KuiButton size="small">Save</KuiButton>
      <KuiButton size="small" variant="outline">Cancel</KuiButton>
    </Row>
  ),
  card: () => (
    <KuiCard className="w-52 gap-2">
      <KuiCardHeader>
        <KuiText variant="label">Weekly digest</KuiText>
        <KuiText variant="caption" muted>Sent every Monday.</KuiText>
      </KuiCardHeader>
      <KuiCardFooter>
        <KuiButton size="small" tabIndex={-1}>Edit</KuiButton>
      </KuiCardFooter>
    </KuiCard>
  ),
  separator: () => (
    <div className="flex w-40 flex-col gap-3">
      <KuiText variant="caption">Profile</KuiText>
      <KuiSeparator />
      <KuiText variant="caption">Billing</KuiText>
    </div>
  ),
  surface: () => (
    <div className="relative h-20 w-40">
      <KuiSurface className="absolute top-0 left-0 h-14 w-28 bg-muted" />
      <KuiSurface className="absolute right-0 bottom-0 h-14 w-28" />
    </div>
  ),
  text: () => (
    <div className="flex items-baseline gap-3">
      <KuiText variant="display">Aa</KuiText>
      <KuiText variant="title">Aa</KuiText>
      <KuiText muted>Aa</KuiText>
    </div>
  ),
};
