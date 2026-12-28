import { ArrowLeft, ArrowRight, Check, ChevronDown, RotateCcw, Search, X } from "lucide-react";
import { useId, useRef, useState } from "react";
import { buttonLink } from "@/components/site/button-link";
import { cn } from "@/lib/cn";
import { type Action, difference, type Item, needsReason, quantity, samples, type Task, update } from "./inventory";
import { Difference, QuantityEntry } from "./quantity-entry";

const field = "h-11 w-full rounded-lg border bg-background px-3 text-base placeholder:text-muted-foreground sm:text-sm";
const primary = cn(buttonLink(), "h-12 flex-auto gap-2 px-3");

function ReviewRow({ item, complete, showErrors, onChange }: {
  item: Item;
  complete: boolean;
  showErrors: boolean;
  onChange: (value: string) => void;
}) {
  const error = showErrors && needsReason(item);
  const errorId = useId();
  return (
    <li className="py-4">
      <div className="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1">
        <h3 className="text-[15px] font-medium tracking-tight">{item.name}</h3>
        <Difference item={item} />
      </div>
      <p className="mt-1 text-[13px] text-muted-foreground">Expected {item.expected} · Counted {quantity(item.quantity)}</p>
      {difference(item) !== 0 && (complete ? (
        <p className="mt-1 wrap-anywhere">{item.reason}</p>
      ) : (
        <label className="mt-3 block text-[13px] font-medium">
          Reason <span className="sr-only">for {item.name}</span>
          <input
            aria-label={`Reason for ${item.name}`}
            aria-describedby={error ? errorId : undefined}
            value={item.reason}
            autoComplete="off"
            spellCheck={false}
            placeholder={item.expected > Number(item.quantity) ? "e.g. Moved to display" : "e.g. Customer return"}
            required
            maxLength={120}
            aria-invalid={error}
            className={cn(field, "mt-1 font-normal", error && "border-destructive")}
            onChange={(event) => onChange(event.target.value)}
          />
          {error && <span id={errorId} role="alert" className="mt-1 block text-red-700 dark:text-red-400">Explain this difference.</span>}
        </label>
      ))}
    </li>
  );
}

function taskStatus(task: Task) {
  if (task.stage === "complete") return "Complete";
  if (task.stage === "review") return "In review";
  return task.items.some((item) => item.quantity !== "") ? "In progress" : "Not started";
}

export function InventoryPreview() {
  const [tasks, setTasks] = useState(samples);
  const [selected, setSelected] = useState(0);
  const [query, setQuery] = useState("");
  const [showErrors, setShowErrors] = useState(false);
  const panel = useRef<HTMLElement>(null);
  const actionButton = useRef<HTMLButtonElement>(null);
  const task = tasks[selected];
  const { stage, items } = task;
  const counting = stage === "count";
  const complete = stage === "complete";
  const counted = items.filter((item) => quantity(item.quantity) !== null).length;
  const differences = items.filter((item) => difference(item)).length;
  const visible = items.filter((item) => `${item.name} ${item.sku}`.toLowerCase().includes(query.trim().toLowerCase()));

  function dispatch(action: Action) {
    setTasks((current) => current.map((entry, index) => index === selected ? update(entry, action) : entry));
  }

  function changeView() {
    setQuery("");
    setShowErrors(false);
    panel.current?.focus({ preventScroll: true });
    requestAnimationFrame(() => {
      const section = panel.current;
      if (!section) return;
      const bounds = section.getBoundingClientRect();
      const top = parseFloat(getComputedStyle(document.documentElement).scrollPaddingTop);
      if (bounds.top < top || bounds.bottom > window.innerHeight) section.scrollIntoView({ block: "start", behavior: "instant" });
    });
  }

  function advance() {
    if (counted !== items.length || (stage === "review" && items.some(needsReason))) {
      setQuery("");
      setShowErrors(true);
      // A search can hide the field that needs attention. Wait for the full list to render.
      requestAnimationFrame(() => {
        const invalid = panel.current?.querySelector<HTMLInputElement>('input[aria-invalid="true"]');
        if (!invalid) return;
        // Keep the field, its label and its error together without starting a second focus scroll.
        invalid.focus({ preventScroll: true });
        invalid.closest("li")?.scrollIntoView({ block: "center", behavior: "instant" });
      });
      return;
    }
    dispatch({ type: counting ? "review" : "submit" });
    changeView();
  }

  return (
    <section ref={panel} tabIndex={-1} aria-label="Inventory count demo" className="mx-auto w-full max-w-[27rem] rounded-3xl border bg-card px-4 pt-3 pb-4 text-sm tabular-nums shadow-lg shadow-black/5 outline-none sm:px-6 sm:pt-5 sm:pb-6 dark:shadow-black/20">
      <div className="flex items-center justify-between gap-2">
        <label className="relative flex min-h-11 cursor-pointer items-center gap-2 rounded-md text-xl font-semibold tracking-tight focus-within:ring-2 focus-within:ring-ring">
          {task.name} <ChevronDown aria-hidden="true" className="size-4" />
          <select
            aria-label="Count task"
            value={selected}
            className="absolute inset-0 w-full cursor-pointer opacity-0"
            onChange={(event) => {
              setSelected(Number(event.target.value));
              setQuery("");
              setShowErrors(false);
            }}
          >
            {tasks.map((entry, index) => <option key={entry.id} value={index}>{entry.name} · {taskStatus(entry)}</option>)}
          </select>
        </label>
        <button type="button" className="-mr-2 flex min-h-11 items-center gap-1.5 rounded-lg px-2 font-medium text-muted-foreground hover:bg-accent hover:text-foreground" onClick={() => {
          setTasks(samples);
          setSelected(0);
          changeView();
        }}>
          <RotateCcw aria-hidden="true" className="size-3.5" /> {complete ? "Start over" : "Reset all"}
        </button>
      </div>
      <div role="status" className="mb-4 flex flex-wrap justify-between gap-x-3 text-[13px] text-muted-foreground">
        <span>Task {task.id} · {taskStatus(task)}</span>
        <span>{counted} of {items.length} counted</span>
      </div>
      {counting ? (
        <>
          <div className="relative">
            <Search aria-hidden="true" className="pointer-events-none absolute top-3.5 left-3.5 size-4 text-muted-foreground" />
            <input
              aria-label="Search by item or SKU"
              className={cn(field, "bg-subtle pr-11 pl-10")}
              autoComplete="off"
              spellCheck={false}
              placeholder="Search by item or SKU"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === "Escape") setQuery("");
              }}
            />
            {query && <button type="button" aria-label="Clear search" className="absolute top-0 right-0 grid size-11 place-items-center" onClick={() => setQuery("")}><X aria-hidden="true" className="size-4" /></button>}
          </div>
          <ul className="mt-1 divide-y">
            {visible.map((item, index) => (
              <QuantityEntry
                key={item.sku}
                item={item}
                showErrors={showErrors}
                onChange={(value) => dispatch({ type: "quantity", sku: item.sku, value })}
                onNext={() => {
                  if (quantity(item.quantity) === null) setShowErrors(true);
                  else (panel.current?.querySelectorAll<HTMLInputElement>("li input")[index + 1] ?? actionButton.current)?.focus();
                }}
              />
            ))}
          </ul>
          {!visible.length && <p className="py-10 text-center text-muted-foreground">No items found. Try a name or SKU.</p>}
        </>
      ) : (
        <>
          <div className="rounded-xl bg-subtle p-3.5">
            <h2 className="flex items-center gap-2 text-base font-semibold">
              {complete ? <><Check aria-hidden="true" className="size-5" /> Demo receipt · {task.id}</> : "Review count"}
            </h2>
            <p className="mt-1 text-muted-foreground">
              {complete ? "Simulated submission. No stock was updated." : differences ? "Add a reason for each difference." : "All counts match the expected quantities."}
            </p>
          </div>
          <ul className="divide-y">
            {items.map((item) => (
              <ReviewRow key={item.sku} item={item} complete={complete} showErrors={showErrors} onChange={(value) => dispatch({ type: "reason", sku: item.sku, value })} />
            ))}
          </ul>
        </>
      )}
      <div className="flex flex-wrap justify-between gap-2 border-t py-4 font-medium">
        <span>{items.length} items total</span>
        <span>{differences} {differences === 1 ? "difference" : "differences"}</span>
      </div>
      {!complete && (
        <div className="flex flex-wrap gap-2">
          {!counting && (
            <button type="button" className={cn(buttonLink("outline"), "h-12 flex-auto gap-1 px-2")} onClick={() => { dispatch({ type: "edit" }); changeView(); }}>
              <ArrowLeft aria-hidden="true" className="size-4" /> Edit counts
            </button>
          )}
          <button ref={actionButton} data-inventory-action="" type="button" className={primary} onClick={advance}>
            {counting ? "Review count" : "Simulate submission"} <ArrowRight aria-hidden="true" className="size-4" />
          </button>
        </div>
      )}
    </section>
  );
}
