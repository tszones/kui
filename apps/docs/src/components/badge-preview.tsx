import { badgeClass } from "@/components/ui";

const variants = [
  { id: "default", label: "Default", text: "Active" },
  { id: "secondary", label: "Secondary", text: "Draft" },
  { id: "outline", label: "Outline", text: "Pending" },
  { id: "destructive", label: "Destructive", text: "Failed" },
] as const;

export function BadgePreview() {
  return (
    <div className="overflow-hidden rounded-xl border bg-background">
      <div className="border-b px-4 py-3">
        <p className="text-sm font-medium">Preview</p>
      </div>
      <div className="flex flex-wrap items-center justify-center gap-3 px-4 py-6 sm:px-8">
        {variants.map((item) => (
          <span key={item.id} className={badgeClass(item.id)}>
            {item.text}
          </span>
        ))}
      </div>
      <p className="border-t px-4 py-3 text-sm text-muted-foreground">
        Badges are non-interactive and have no click handler.
      </p>
    </div>
  );
}
