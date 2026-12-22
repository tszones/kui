import cardSource from "@registry/components/card/files/KuiCard.kt?highlight&fun=KuiCard";
import { ChevronDown, FileCode2, Folder } from "lucide-react";
import { Command } from "@/components/docs/command";
import { KotlinCode } from "@/components/docs/kotlin-code";
import { cn } from "@/lib/cn";
import { resolveItems, SOURCE_DIR } from "@/lib/registry";

const ITEM = "card";

/** `ui/components/card/KuiCard.kt` and friends, grouped by folder with the requested component first. */
function folders() {
  const files = resolveItems(ITEM).flatMap((item) => item.files.map((file) => file.target.replace(/^ui\//, "")));
  const groups = new Map<string, string[]>();
  for (const file of files.reverse()) {
    const slash = file.lastIndexOf("/");
    const folder = file.slice(0, slash);
    groups.set(folder, [...(groups.get(folder) ?? []), file.slice(slash + 1)].sort());
  }
  return [...groups];
}

export function Ownership() {
  return (
    <div className="overflow-hidden rounded-2xl border bg-background">
      <Command className="my-0 rounded-none border-0 border-b py-2">{`kui add ${ITEM}`}</Command>
      <div className="grid md:grid-cols-[19rem_minmax(0,1fr)]">
        <div className="border-b p-4 font-mono text-[13px] leading-7 md:border-r md:border-b-0">
          <p className="truncate text-muted-foreground">{SOURCE_DIR.split("/").slice(0, 1)}/…/kotlin/ui</p>
          {folders().map(([folder, files]) => (
            <div key={folder}>
              <p className="flex items-center gap-1.5">
                <ChevronDown aria-hidden="true" className="size-3 text-muted-foreground" />
                <Folder aria-hidden="true" className="size-3.5 text-muted-foreground" />
                {folder}
              </p>
              <ul className={cn(folder === "theme" && "max-md:hidden")}>
                {files.map((file) => {
                  const current = file === "KuiCard.kt";
                  return (
                    <li key={file} className={cn("ml-4 flex items-center gap-1.5 rounded-md px-2", current ? "bg-secondary font-medium" : "text-muted-foreground")}>
                      <FileCode2 aria-hidden="true" className="size-3.5 shrink-0" />
                      {file}
                    </li>
                  );
                })}
              </ul>
            </div>
          ))}
        </div>
        <KotlinCode source={cardSource} className="max-md:max-h-96" />
      </div>
    </div>
  );
}
