import { Archive, Bell, CircleAlert, CircleCheck, Copy, Ellipsis, Heart, Info, Pencil, Plus, Search, Settings, Trash2 } from "lucide-react";
import { type ReactNode, useId, useState } from "react";
import {
  KuiAlert,
  KuiAlertDescription,
  KuiAlertTitle,
  KuiBadge,
  KuiButton,
  KuiCard,
  KuiCardContent,
  KuiCardDescription,
  KuiCardFooter,
  KuiCardHeader,
  KuiCardTitle,
  KuiCheckbox,
  KuiDialog,
  KuiDialogContent,
  KuiDialogDescription,
  KuiDialogFooter,
  KuiDialogHeader,
  KuiDialogTitle,
  KuiIconButton,
  KuiInput,
  KuiLabel,
  KuiPasswordInput,
  KuiProgress,
  KuiRadioButton,
  KuiRadioGroup,
  KuiSeparator,
  KuiSkeleton,
  KuiSpinner,
  KuiSurface,
  KuiSwitch,
  KuiText,
  KuiTextarea,
  KuiToggleRow,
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

function Stack({ children }: { children: ReactNode }) {
  return <div className="flex w-full max-w-80 flex-col gap-4">{children}</div>;
}

/** A label above a field, 8px apart. */
function Field({ label, disabled, error, children }: { label: string; disabled?: boolean; error?: string; children: (id: string) => ReactNode }) {
  const id = useId();
  return (
    <div className="flex w-full flex-col gap-2">
      <KuiLabel htmlFor={id} disabled={disabled}>{label}</KuiLabel>
      {children(id)}
      {error ? <KuiText variant="caption" className="text-destructive">{error}</KuiText> : null}
    </div>
  );
}

function EmailError() {
  const [value, setValue] = useState("ada.example.com");
  const invalid = !value.includes("@");
  return (
    <Field label="Email" error={invalid ? "Enter a valid email address" : undefined}>
      {(id) => <KuiInput id={id} value={value} onChange={(event) => setValue(event.target.value)} error={invalid} />}
    </Field>
  );
}

function PasswordToggle() {
  const [visible, setVisible] = useState(false);
  return (
    <Field label="Password">
      {(id) => (
        <KuiPasswordInput
          id={id}
          defaultValue="correct-horse"
          visible={visible}
          trailing={
            <button type="button" aria-pressed={visible} onClick={() => setVisible(!visible)} className="rounded-sm text-sm leading-5 text-muted-foreground">
              {visible ? "Hide" : "Show"}
            </button>
          }
        />
      )}
    </Field>
  );
}

function DigitsOnly() {
  const [value, setValue] = useState("1024");
  return (
    <Field label="Port">
      {(id) => <KuiInput id={id} inputMode="numeric" value={value} onChange={(event) => setValue(event.target.value.replace(/\D/g, ""))} />}
    </Field>
  );
}

function Radios({ options, initial, disabled }: { options: string[]; initial: string; disabled?: string[] }) {
  const name = useId();
  return (
    <KuiRadioGroup aria-label="Plan">
      {options.map((option) => (
        <KuiToggleRow key={option} label={option} disabled={disabled?.includes(option)}>
          <KuiRadioButton name={name} defaultChecked={option === initial} disabled={disabled?.includes(option)} />
        </KuiToggleRow>
      ))}
    </KuiRadioGroup>
  );
}

function UploadProgress() {
  const [percent, setPercent] = useState(40);
  const step = (by: number) => setPercent(Math.min(100, Math.max(0, percent + by)));
  return (
    <Stack>
      <KuiProgress label="Upload" progress={percent / 100} />
      <Row>
        <KuiButton variant="outline" size="small" disabled={percent === 0} onClick={() => step(-20)}>Back</KuiButton>
        <KuiButton variant="outline" size="small" disabled={percent === 100} onClick={() => step(20)}>Next</KuiButton>
      </Row>
    </Stack>
  );
}

function PersonSkeleton() {
  return (
    <div className="flex items-center gap-3">
      <KuiSkeleton className="size-10 shrink-0 rounded-full" />
      <div className="flex flex-col gap-2">
        <KuiSkeleton className="h-4 w-50" />
        <KuiSkeleton className="h-4 w-35" />
      </div>
    </div>
  );
}

type DialogDemoProps = {
  trigger: string;
  destructive?: boolean;
  dismissOnBackPress?: boolean;
  dismissOnClickOutside?: boolean;
  children: (close: () => void) => ReactNode;
};

/** A button and the dialog it opens. */
function DialogDemo({ trigger, destructive, children, ...props }: DialogDemoProps) {
  const [open, setOpen] = useState(false);
  const close = () => setOpen(false);
  return (
    <>
      <KuiButton variant={destructive ? "destructive" : "outline"} onClick={() => setOpen(true)}>{trigger}</KuiButton>
      <KuiDialog open={open} onDismissRequest={close} {...props}>{children(close)}</KuiDialog>
    </>
  );
}

const terms = [
  "You keep the rights to everything you upload. We store it and show it to the people you share it with.",
  "You can export or delete your projects at any time. Backups are removed after 30 days.",
  "Do not upload anything that you are not allowed to share.",
];

/** Used by `<ComponentPreview name="…">` in MDX. */
export const previews: Record<string, () => ReactNode> = {
  alert: () => (
    <KuiAlert className="max-w-105" icon={<Info />}>
      <KuiAlertTitle>Scheduled maintenance</KuiAlertTitle>
      <KuiAlertDescription>Projects are read-only on Sunday from 02:00 to 03:00.</KuiAlertDescription>
    </KuiAlert>
  ),
  "alert-variants": () => (
    <div className="flex w-full max-w-105 flex-col gap-4">
      <KuiAlert icon={<Info />}>
        <KuiAlertTitle>Your export is ready</KuiAlertTitle>
        <KuiAlertDescription>The link works for 24 hours.</KuiAlertDescription>
      </KuiAlert>
      <KuiAlert variant="destructive" icon={<CircleAlert />}>
        <KuiAlertTitle>Payment failed</KuiAlertTitle>
        <KuiAlertDescription>Your card was declined. Update it before March 1 to keep the Team plan.</KuiAlertDescription>
      </KuiAlert>
    </div>
  ),
  "alert-title-only": () => (
    <KuiAlert className="max-w-105" variant="destructive">
      <KuiAlertTitle>Connection lost</KuiAlertTitle>
    </KuiAlert>
  ),
  "alert-action": () => (
    <KuiAlert className="max-w-105" icon={<Info />}>
      <KuiAlertTitle>Version 2.4 is available</KuiAlertTitle>
      <KuiAlertDescription>Restart the app to update.</KuiAlertDescription>
      <KuiButton size="small" variant="outline" className="mt-2">Restart</KuiButton>
    </KuiAlert>
  ),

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

  dialog: () => (
    <DialogDemo trigger="Share">
      {(close) => (
        <>
          <KuiDialogHeader>
            <KuiDialogTitle>Share this project</KuiDialogTitle>
            <KuiDialogDescription>Anyone with the link can view it. Only members can make changes.</KuiDialogDescription>
          </KuiDialogHeader>
          <KuiDialogFooter>
            <KuiButton onClick={close}>Copy link</KuiButton>
          </KuiDialogFooter>
        </>
      )}
    </DialogDemo>
  ),
  "dialog-form": () => (
    <DialogDemo trigger="Edit profile">
      {(close) => (
        <>
          <KuiDialogHeader>
            <KuiDialogTitle>Edit profile</KuiDialogTitle>
            <KuiDialogDescription>Other members see this next to your comments.</KuiDialogDescription>
          </KuiDialogHeader>
          <KuiDialogContent>
            <Field label="Name">{(id) => <KuiInput id={id} defaultValue="Ada Park" autoComplete="off" />}</Field>
            <Field label="About">{(id) => <KuiTextarea id={id} placeholder="What do you work on?" />}</Field>
            <KuiToggleRow label="Show my profile to everyone"><KuiCheckbox defaultChecked /></KuiToggleRow>
          </KuiDialogContent>
          <KuiDialogFooter>
            <KuiButton variant="outline" onClick={close}>Cancel</KuiButton>
            <KuiButton onClick={close}>Save</KuiButton>
          </KuiDialogFooter>
        </>
      )}
    </DialogDemo>
  ),
  "dialog-confirm": () => (
    <DialogDemo trigger="Delete project" destructive dismissOnClickOutside={false}>
      {(close) => (
        <>
          <KuiDialogHeader>
            <KuiDialogTitle>Delete Aurora?</KuiDialogTitle>
            <KuiDialogDescription>The project and its 48 files are removed for everyone. This cannot be undone.</KuiDialogDescription>
          </KuiDialogHeader>
          <KuiDialogFooter>
            <KuiButton variant="outline" onClick={close}>Cancel</KuiButton>
            <KuiButton variant="destructive" onClick={close}>Delete</KuiButton>
          </KuiDialogFooter>
        </>
      )}
    </DialogDemo>
  ),
  "dialog-long": () => (
    <DialogDemo trigger="Terms">
      {(close) => (
        <>
          <KuiDialogHeader>
            <KuiDialogTitle>Terms of service</KuiDialogTitle>
            <KuiDialogDescription>Last changed on March 1.</KuiDialogDescription>
          </KuiDialogHeader>
          <KuiDialogContent>
            {Array.from({ length: 24 }, (_, index) => (
              <KuiText key={index}>{index + 1}. {terms[index % terms.length]}</KuiText>
            ))}
          </KuiDialogContent>
          <KuiDialogFooter>
            <KuiButton onClick={close}>Accept</KuiButton>
          </KuiDialogFooter>
        </>
      )}
    </DialogDemo>
  ),

  icon: () => (
    <Row>
      <KuiButton><Search aria-hidden="true" className="mr-2 size-4" />Search</KuiButton>
      <KuiIconButton label="Settings" variant="outline"><Settings /></KuiIconButton>
      <CircleCheck role="img" aria-label="Saved" className="size-4" />
    </Row>
  ),
  "icon-color": () => (
    <Row>
      <KuiButton aria-label="Like"><Heart className="size-4" /></KuiButton>
      <KuiButton variant="secondary" aria-label="Like"><Heart className="size-4" /></KuiButton>
      <KuiButton variant="destructive" aria-label="Like"><Heart className="size-4" /></KuiButton>
      <Heart role="img" aria-label="Liked" className="size-4 text-destructive" />
    </Row>
  ),
  "icon-size": () => (
    <div className="flex flex-wrap items-center justify-center gap-6">
      <Bell role="img" aria-label="Notifications" className="size-4" />
      <Bell role="img" aria-label="Notifications" className="size-6" />
      <Bell role="img" aria-label="Notifications" className="size-12" />
      <Bell role="img" aria-label="Notifications" strokeWidth={1} className="size-12" />
    </div>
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

  progress: () => (
    <Stack>
      <div className="flex flex-col gap-2">
        <div className="flex justify-between gap-3">
          <KuiText variant="label">Uploading photos</KuiText>
          <KuiText muted>64%</KuiText>
        </div>
        <KuiProgress label="Uploading photos" progress={0.64} />
      </div>
    </Stack>
  ),
  "progress-values": () => (
    <Stack>
      {[0, 0.25, 0.64, 1].map((value) => (
        <KuiProgress key={value} label="Example" progress={value} />
      ))}
    </Stack>
  ),
  "progress-animated": () => <UploadProgress />,

  separator: () => (
    <div className="flex w-full max-w-80 flex-col gap-3">
      <KuiText variant="label">Kui</KuiText>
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

  skeleton: () => <PersonSkeleton />,
  "skeleton-shapes": () => (
    <Row>
      <KuiSkeleton className="size-12 rounded-full" />
      <KuiSkeleton className="h-12 w-24" />
      <KuiSkeleton className="h-12 w-24 rounded-none" />
    </Row>
  ),
  "skeleton-card": () => (
    <KuiCard className="max-w-80">
      <KuiSkeleton className="h-36" />
      <KuiSkeleton className="h-5 w-40" />
      <div className="flex flex-col gap-2">
        <KuiSkeleton className="h-4" />
        <KuiSkeleton className="h-4 w-52" />
      </div>
    </KuiCard>
  ),

  spinner: () => (
    <div className="flex items-center gap-2">
      <KuiSpinner />
      <KuiText>Loading invoices</KuiText>
    </div>
  ),
  "spinner-sizes": () => (
    <Row>
      <KuiSpinner label="Loading" />
      <KuiSpinner label="Loading" size={24} />
      <KuiSpinner label="Loading" size={32} />
    </Row>
  ),
  "spinner-colors": () => (
    <Row>
      <KuiSpinner label="Loading" size={24} />
      <KuiSpinner label="Loading" size={24} className="text-muted-foreground" />
      <KuiSpinner label="Loading" size={24} className="text-destructive" />
    </Row>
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

  checkbox: () => (
    <KuiToggleRow label="Remember me"><KuiCheckbox defaultChecked /></KuiToggleRow>
  ),
  "checkbox-states": () => (
    <div className="flex flex-col gap-2">
      <KuiToggleRow label="Checked"><KuiCheckbox defaultChecked /></KuiToggleRow>
      <KuiToggleRow label="Unchecked"><KuiCheckbox /></KuiToggleRow>
      <KuiToggleRow label="Disabled, checked" disabled><KuiCheckbox defaultChecked disabled /></KuiToggleRow>
      <KuiToggleRow label="Disabled, unchecked" disabled><KuiCheckbox disabled /></KuiToggleRow>
    </div>
  ),
  "checkbox-alone": () => <KuiCheckbox defaultChecked aria-label="Select row" />,

  input: () => (
    <Stack>
      <Field label="Email">{(id) => <KuiInput id={id} type="email" autoComplete="off" placeholder="you@example.com" />}</Field>
    </Stack>
  ),
  "input-states": () => (
    <Stack>
      <Field label="Default">{(id) => <KuiInput id={id} placeholder="Placeholder" />}</Field>
      <Field label="Read-only">{(id) => <KuiInput id={id} readOnly value="Read-only value" />}</Field>
      <Field label="Disabled" disabled>{(id) => <KuiInput id={id} disabled value="Disabled value" />}</Field>
    </Stack>
  ),
  "input-error": () => <Stack><EmailError /></Stack>,
  "input-icons": () => (
    <Stack>
      <Field label="Handle">{(id) => <KuiInput id={id} defaultValue="kui" leading={<KuiText muted>@</KuiText>} />}</Field>
      <Field label="Price">{(id) => <KuiInput id={id} inputMode="decimal" defaultValue="24" trailing={<KuiText muted>USD</KuiText>} />}</Field>
    </Stack>
  ),
  "input-password": () => <Stack><PasswordToggle /></Stack>,
  "input-filter": () => <Stack><DigitsOnly /></Stack>,

  label: () => (
    <Stack>
      <Field label="Project name">{(id) => <KuiInput id={id} placeholder="kui" />}</Field>
    </Stack>
  ),
  "label-states": () => (
    <Row>
      <KuiLabel>Enabled</KuiLabel>
      <KuiLabel disabled>Disabled</KuiLabel>
    </Row>
  ),
  "label-row": () => (
    <KuiToggleRow label="Email notifications"><KuiSwitch defaultChecked /></KuiToggleRow>
  ),

  "radio-group": () => <Radios options={["Free", "Pro", "Team"]} initial="Pro" />,
  "radio-group-states": () => <Radios options={["Selected", "Unselected", "Disabled"]} initial="Selected" disabled={["Disabled"]} />,

  switch: () => (
    <KuiToggleRow label="Email notifications"><KuiSwitch defaultChecked /></KuiToggleRow>
  ),
  "switch-states": () => (
    <div className="flex flex-col gap-2">
      <KuiToggleRow label="On"><KuiSwitch defaultChecked /></KuiToggleRow>
      <KuiToggleRow label="Off"><KuiSwitch /></KuiToggleRow>
      <KuiToggleRow label="Disabled, on" disabled><KuiSwitch defaultChecked disabled /></KuiToggleRow>
      <KuiToggleRow label="Disabled, off" disabled><KuiSwitch disabled /></KuiToggleRow>
    </div>
  ),
  "switch-settings": () => (
    <div className="flex w-full max-w-80 flex-col gap-3">
      <KuiToggleRow label="Weekly summary" className="w-full flex-row-reverse justify-between"><KuiSwitch defaultChecked /></KuiToggleRow>
      <KuiSeparator />
      <KuiToggleRow label="Product news" className="w-full flex-row-reverse justify-between"><KuiSwitch /></KuiToggleRow>
    </div>
  ),

  textarea: () => (
    <Stack>
      <Field label="Notes">{(id) => <KuiTextarea id={id} placeholder="Anything we should know?" />}</Field>
    </Stack>
  ),
  "textarea-states": () => (
    <Stack>
      <Field label="Error" error="Write at least one sentence">{(id) => <KuiTextarea id={id} error minLines={2} defaultValue="Hm" />}</Field>
      <Field label="Read-only">{(id) => <KuiTextarea id={id} readOnly minLines={2} value="Read-only value" />}</Field>
      <Field label="Disabled" disabled>{(id) => <KuiTextarea id={id} disabled minLines={2} value="Disabled value" />}</Field>
    </Stack>
  ),
  "textarea-lines": () => (
    <Stack>
      <Field label="Message">{(id) => <KuiTextarea id={id} minLines={2} maxLines={4} placeholder="Grows from 2 to 4 lines" />}</Field>
    </Stack>
  ),
};

/** Tiles on `/docs/components`, keyed by page slug. A page without one shows its main preview. */
export const thumbnails: Record<string, () => ReactNode> = {
  alert: () => (
    <KuiAlert className="w-52" icon={<CircleAlert />} variant="destructive">
      <KuiAlertTitle>Payment failed</KuiAlertTitle>
      <KuiAlertDescription>Update your card.</KuiAlertDescription>
    </KuiAlert>
  ),
  progress: () => (
    <div className="flex w-44 flex-col gap-2">
      <div className="flex justify-between">
        <KuiText variant="label">Uploading</KuiText>
        <KuiText muted>64%</KuiText>
      </div>
      <KuiProgress label="Uploading" progress={0.64} />
    </div>
  ),
  skeleton: () => (
    <div className="flex items-center gap-3">
      <KuiSkeleton className="size-10 shrink-0 rounded-full" />
      <div className="flex flex-col gap-2">
        <KuiSkeleton className="h-4 w-28 max-sm:w-22" />
        <KuiSkeleton className="h-4 w-20 max-sm:w-16" />
      </div>
    </div>
  ),
  spinner: () => <KuiSpinner size={32} />,
  icon: () => (
    <div className="flex items-center gap-5">
      <Bell className="size-6" />
      <Heart className="size-6" />
      <Search className="size-6" />
      <Settings className="size-6 max-sm:hidden" />
    </div>
  ),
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
  dialog: () => (
    <div className="flex w-52 max-w-full flex-col gap-3 rounded-kui-lg border bg-card p-4 shadow-lg max-sm:p-3">
      <div className="flex flex-col gap-1">
        <KuiText variant="label">Delete Aurora?</KuiText>
        <KuiText variant="caption" muted>This cannot be undone.</KuiText>
      </div>
      <div className="flex justify-end gap-2">
        <KuiButton size="small" variant="outline" className="max-sm:hidden">Cancel</KuiButton>
        <KuiButton size="small" variant="destructive">Delete</KuiButton>
      </div>
    </div>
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
  checkbox: () => (
    <div className="flex flex-col gap-2.5">
      <KuiToggleRow label="Remember me"><KuiCheckbox defaultChecked /></KuiToggleRow>
      <KuiToggleRow label="Send updates"><KuiCheckbox /></KuiToggleRow>
    </div>
  ),
  input: () => <KuiInput className="w-44 max-w-full" aria-label="Email" placeholder="you@example.com" />,
  label: () => (
    <div className="flex w-44 flex-col gap-2">
      <KuiLabel>Project name</KuiLabel>
      <span className="h-9 rounded-kui-md border border-dashed border-foreground/20" />
    </div>
  ),
  "radio-group": () => <Radios options={["Free", "Pro", "Team"]} initial="Pro" />,
  switch: () => (
    <div className="flex flex-col gap-2.5">
      <KuiToggleRow label="Notifications"><KuiSwitch defaultChecked /></KuiToggleRow>
      <KuiToggleRow label="Newsletter"><KuiSwitch /></KuiToggleRow>
    </div>
  ),
  textarea: () => <KuiTextarea className="w-44" aria-label="Notes" placeholder="Anything we should know?" />,
};
