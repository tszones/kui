import { Bold, Ellipsis, Italic, Link2, List, Undo2 } from "lucide-react";
import { type ReactNode, useId } from "react";
import {
  KuiBadge,
  KuiButton,
  KuiCard,
  KuiCardContent,
  KuiCardDescription,
  KuiCardFooter,
  KuiCardHeader,
  KuiCardTitle,
  KuiCheckbox,
  KuiIconButton,
  KuiInput,
  KuiLabel,
  KuiPasswordInput,
  KuiRadioButton,
  KuiRadioGroup,
  KuiSeparator,
  KuiSurface,
  KuiSwitch,
  KuiText,
  KuiTextarea,
  KuiToggleRow,
} from "@/components/kui";

function CreateProject() {
  return (
    <KuiCard>
      <KuiCardHeader>
        <KuiCardTitle>Create project</KuiCardTitle>
        <KuiCardDescription>One codebase for every screen you ship to.</KuiCardDescription>
      </KuiCardHeader>
      <KuiCardContent>
        {["Android", "iOS", "Desktop"].map((name) => (
          <KuiSurface key={name} className="flex items-center justify-between gap-3 rounded-kui-md px-3 py-2.5">
            <KuiText variant="label">{name}</KuiText>
            <KuiBadge variant="secondary">Included</KuiBadge>
          </KuiSurface>
        ))}
      </KuiCardContent>
      <KuiCardFooter>
        <KuiButton variant="outline">Cancel</KuiButton>
        <KuiButton>Create</KuiButton>
      </KuiCardFooter>
    </KuiCard>
  );
}

/** Mirrors `SignInForm` in `apps/showcase`. */
function SignIn() {
  const id = useId();
  return (
    <KuiCard>
      <KuiCardHeader>
        <KuiCardTitle>Sign in</KuiCardTitle>
        <KuiCardDescription>Enter your email and password to continue.</KuiCardDescription>
      </KuiCardHeader>
      <KuiCardContent className="gap-4">
        <div className="flex flex-col gap-2">
          <KuiLabel htmlFor={`${id}-email`}>Email</KuiLabel>
          <KuiInput id={`${id}-email`} type="email" autoComplete="off" placeholder="you@example.com" />
        </div>
        <div className="flex flex-col gap-2">
          <KuiLabel htmlFor={`${id}-password`}>Password</KuiLabel>
          <KuiPasswordInput id={`${id}-password`} placeholder="Your password" />
        </div>
        <KuiToggleRow label="Remember me"><KuiCheckbox /></KuiToggleRow>
      </KuiCardContent>
      <KuiButton className="w-full">Sign in</KuiButton>
    </KuiCard>
  );
}

/** Mirrors `PreferencesForm` in `apps/showcase`. */
function Preferences() {
  const id = useId();
  return (
    <KuiCard>
      <KuiCardHeader>
        <KuiCardTitle>Preferences</KuiCardTitle>
        <KuiCardDescription>Choose a plan and how we contact you.</KuiCardDescription>
      </KuiCardHeader>
      <KuiCardContent className="gap-4">
        <div className="flex flex-col gap-2">
          <KuiText variant="label" id={`${id}-plan`}>Plan</KuiText>
          <KuiRadioGroup aria-labelledby={`${id}-plan`}>
            {["Free", "Pro", "Team"].map((plan) => (
              <KuiToggleRow key={plan} label={plan}><KuiRadioButton name={`${id}-plan`} defaultChecked={plan === "Pro"} /></KuiToggleRow>
            ))}
          </KuiRadioGroup>
        </div>
        <KuiToggleRow label="Email notifications"><KuiSwitch defaultChecked /></KuiToggleRow>
        <div className="flex flex-col gap-2">
          <KuiLabel htmlFor={`${id}-notes`}>Notes</KuiLabel>
          <KuiTextarea id={`${id}-notes`} maxLines={6} placeholder="Anything we should know?" />
        </div>
      </KuiCardContent>
      <KuiCardFooter>
        <KuiButton>Save preferences</KuiButton>
      </KuiCardFooter>
    </KuiCard>
  );
}

function Release() {
  return (
    <KuiCard>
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
  );
}

function EditorToolbar() {
  return (
    <KuiSurface className="flex items-center gap-1 p-1.5">
      <KuiIconButton label="Undo" variant="ghost" size="small"><Undo2 /></KuiIconButton>
      <KuiSeparator orientation="vertical" className="mx-1 my-1.5" />
      <KuiIconButton label="Bold" variant="secondary" size="small"><Bold /></KuiIconButton>
      <KuiIconButton label="Italic" variant="ghost" size="small"><Italic /></KuiIconButton>
      <KuiIconButton label="Link" variant="ghost" size="small"><Link2 /></KuiIconButton>
      <KuiIconButton label="List" variant="ghost" size="small"><List /></KuiIconButton>
      <KuiButton size="small" className="ml-auto">Publish</KuiButton>
    </KuiSurface>
  );
}

function Members() {
  const members = [
    ["Ada Park", "ada@example.com", "Owner", "default"],
    ["Noah Lindqvist", "noah@example.com", "Editor", "secondary"],
    ["Mira Costa", "mira@example.com", "Viewer", "outline"],
  ] as const;
  return (
    <KuiCard>
      <KuiCardHeader>
        <KuiCardTitle>Members</KuiCardTitle>
        <KuiCardDescription>People with access to this workspace.</KuiCardDescription>
      </KuiCardHeader>
      <KuiCardContent className="gap-4">
        {members.map(([name, email, role, variant], index) => (
          <div key={email} className="contents">
            {index > 0 ? <KuiSeparator /> : null}
            <div className="flex items-center gap-3">
              <div className="min-w-0 flex-1">
                <KuiText variant="label" className="truncate">{name}</KuiText>
                <KuiText variant="caption" muted className="truncate">{email}</KuiText>
              </div>
              <KuiBadge variant={variant}>{role}</KuiBadge>
              <KuiIconButton label={`Options for ${name}`} variant="ghost" size="small"><Ellipsis /></KuiIconButton>
            </div>
          </div>
        ))}
      </KuiCardContent>
    </KuiCard>
  );
}

function Plan() {
  const usage = [
    ["Seats", "8 of 10"],
    ["Storage", "42 of 100 GB"],
    ["Build minutes", "1,280 of 3,000"],
  ] as const;
  return (
    <KuiCard>
      <div className="flex items-start justify-between gap-3">
        <KuiCardHeader>
          <KuiCardTitle>Team plan</KuiCardTitle>
          <KuiCardDescription>Renews on March 1.</KuiCardDescription>
        </KuiCardHeader>
        <KuiBadge variant="outline">Monthly</KuiBadge>
      </div>
      <div className="flex items-baseline gap-1.5 py-1">
        <KuiText variant="display">$24</KuiText>
        <KuiText muted>per seat</KuiText>
      </div>
      <KuiSeparator />
      <KuiCardContent className="gap-3">
        {usage.map(([label, value]) => (
          <div key={label} className="flex justify-between gap-3">
            <KuiText muted>{label}</KuiText>
            <KuiText variant="label">{value}</KuiText>
          </div>
        ))}
      </KuiCardContent>
      <KuiSeparator />
      <KuiCardFooter>
        <KuiButton variant="ghost">Compare</KuiButton>
        <KuiButton variant="secondary">Manage plan</KuiButton>
      </KuiCardFooter>
    </KuiCard>
  );
}

/** One array per column, close to equal in height; the last panel of each absorbs the rest. Phones skip that panel in columns 2 and 3. */
const columns: (() => ReactNode)[][] = [
  [SignIn, Members],
  [EditorToolbar, Preferences, Release],
  [Plan, CreateProject],
];

export function Panels() {
  return (
    <div className="grid gap-4 rounded-2xl border bg-subtle p-4 md:grid-cols-2 md:gap-5 md:p-6 lg:grid-cols-3">
      {columns.map((panels, index) => (
        <div
          key={index}
          className="flex min-w-0 flex-col gap-4 *:last:grow md:gap-5 max-md:not-first:*:last:hidden md:max-lg:last:col-span-2 md:max-lg:last:grid md:max-lg:last:grid-cols-2"
        >
          {panels.map((Panel) => (
            <Panel key={Panel.name} />
          ))}
        </div>
      ))}
    </div>
  );
}
