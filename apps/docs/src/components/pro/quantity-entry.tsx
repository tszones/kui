import { Minus, Plus } from "lucide-react";
import { useId } from "react";
import { cn } from "@/lib/cn";
import { difference, type Item, quantity } from "./inventory";

export function Difference({ item }: { item: Item }) {
  const delta = difference(item);
  if (delta === null) return null;
  if (!delta) return <span className="text-muted-foreground">Match</span>;
  return (
    <span className={cn("font-medium", delta < 0 ? "text-amber-800 dark:text-amber-400" : "text-teal-700 dark:text-teal-400")}>
      {delta < 0 ? `${-delta} short` : `${delta} extra`}
    </span>
  );
}

const step = "grid size-11 shrink-0 place-items-center rounded-lg hover:bg-accent disabled:text-muted-foreground/40";

export function QuantityEntry({ item, showErrors, onChange, onNext }: {
  item: Item;
  showErrors: boolean;
  onChange: (value: string) => void;
  onNext: () => void;
}) {
  const id = useId();
  const count = quantity(item.quantity);
  const invalid = count === null && (showErrors || item.quantity !== "");
  return (
    <li className="py-3.5 sm:py-4">
      <div className="flex items-center justify-between gap-2">
        <div className="min-w-0 wrap-anywhere">
          <label htmlFor={id} className="block text-[15px] font-medium tracking-tight">{item.name}</label>
          <p className="mt-0.5 font-mono text-xs text-muted-foreground">{item.sku}</p>
        </div>
        <div className={cn("flex shrink-0 items-center rounded-xl border bg-background shadow-xs focus-within:border-ring", invalid && "border-destructive")}>
          <button type="button" className={step} aria-label={`Decrease ${item.name}`} disabled={!count} onClick={() => count && onChange(String(count - 1))}>
            <Minus aria-hidden="true" className="size-4" />
          </button>
          <input
            id={id}
            className="h-11 w-[3.25rem] border-x text-center text-lg font-semibold sm:w-14"
            inputMode="numeric"
            enterKeyHint="next"
            autoComplete="off"
            spellCheck={false}
            placeholder="–"
            value={item.quantity}
            aria-invalid={invalid}
            aria-describedby={`${id}-detail`}
            onFocus={(event) => event.currentTarget.select()}
            onChange={(event) => onChange(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Enter" && !event.nativeEvent.isComposing) onNext();
            }}
          />
          <button type="button" className={step} aria-label={`Increase ${item.name}`} disabled={count === 9999 || (count === null && item.quantity !== "")} onClick={() => onChange(String((count ?? 0) + 1))}>
            <Plus aria-hidden="true" className="size-4" />
          </button>
        </div>
      </div>
      <div id={`${id}-detail`} className="mt-1.5 flex flex-wrap justify-between gap-x-2 text-[13px] leading-5">
        <span className="text-muted-foreground">Expected {item.expected}</span>
        <span aria-live="polite">
          {invalid ? <span className="text-red-700 dark:text-red-400">Enter 0–9999 in whole units</span> : <Difference item={item} />}
        </span>
      </div>
    </li>
  );
}
