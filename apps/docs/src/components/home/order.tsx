import { Heart, Minus, Plus } from "lucide-react";
import { memo, useEffect, useId, useRef, useState } from "react";
import {
  KuiBadge,
  KuiButton,
  KuiCard,
  KuiCardContent,
  KuiCardDescription,
  KuiCardHeader,
  KuiCardTitle,
  KuiCheckbox,
  KuiIconButton,
  KuiInput,
  KuiLabel,
  KuiRadioButton,
  KuiRadioGroup,
  KuiSeparator,
  KuiSurface,
  KuiSwitch,
  KuiText,
  KuiTextarea,
  KuiToggleRow,
} from "@/components/kui";
import { cn } from "@/lib/cn";

const sizes = [
  ["Small", 3.6],
  ["Medium", 4.2],
  ["Large", 4.8],
] as const;
const drinks = [
  ["Flat white", "Double shot, steamed milk.", 0],
  ["Cappuccino", "Double shot, thick foam.", 0.2],
  ["Filter", "Kenya, brewed to order.", -0.8],
] as const;
const extras = [
  ["Oat milk", 0.6],
  ["Extra shot", 0.8],
] as const;
const money = (value: number) => `$${value.toFixed(2)}`;

/** `KuiCard` draws its border over the content, so a wider one must not move anything. */
const card = "border-0 p-[17px] shadow-[inset_0_0_0_var(--kui-card-border)_var(--border)]";

/** A working order screen made of the replicas; `.kui-edited` around it carries the edited theme. */
export const Order = memo(function Order({ className }: { className?: string }) {
  const id = useId();
  const [drink, setDrink] = useState(0);
  const [size, setSize] = useState(1);
  const [picked, setPicked] = useState([true, false]);
  const [count, setCount] = useState(1);
  const [items, setItems] = useState([
    { name: "Cortado", note: "Small", price: 3.4, count: 2 },
    { name: "Banana bread", note: "Warm", price: 3.8, count: 1 },
    { name: "Orange juice", note: "No ice", price: 4.5, count: 1 },
  ]);
  const [saved, setSaved] = useState(false);
  const [stage, setStage] = useState<"open" | "sending" | "placed">("open");
  const timer = useRef<number>(undefined);
  useEffect(() => () => window.clearTimeout(timer.current), []);
  const [drinkName, about, base] = drinks[drink]!;
  const unit = sizes[size]![1] + base + extras.reduce((sum, [, price], index) => sum + (picked[index] ? price : 0), 0);
  const subtotal = items.reduce((sum, item) => sum + item.price * item.count, 0);

  function add() {
    const note = [sizes[size]![0], ...extras.filter((_, index) => picked[index]).map(([name]) => name.toLowerCase())].join(", ");
    setItems((now) => [...now.filter((item) => item.name !== drinkName), { name: drinkName, note, price: unit, count }]);
  }

  function place() {
    if (stage === "placed") {
      setItems([]);
      setStage("open");
      return;
    }
    setStage("sending");
    timer.current = window.setTimeout(() => setStage("placed"), 900);
  }

  return (
    <div className={cn("@container flex flex-col", className)}>
      <div className="border-b px-4 md:px-6">
        <div className="flex h-14 max-w-[43.5rem] items-center gap-3">
          <KuiText variant="title">Corner Coffee</KuiText>
          <KuiBadge variant="secondary">Open until 6</KuiBadge>
          <KuiIconButton label={saved ? "Saved shop" : "Save shop"} aria-pressed={saved} variant="ghost" className="ml-auto" onClick={() => setSaved(!saved)}>
            <Heart className={cn(saved && "fill-current")} />
          </KuiIconButton>
        </div>
      </div>
      <div className="grid max-w-[46.5rem] items-start gap-4 p-4 md:p-6 lg:mt-14 @lg:grid-cols-2">
        <div role="group" aria-label="Drink" className="flex gap-2 @lg:col-span-2">
          {drinks.map(([name], index) => (
            <KuiButton key={name} variant={index === drink ? "default" : "outline"} aria-pressed={index === drink} onClick={() => setDrink(index)}>
              {name}
            </KuiButton>
          ))}
        </div>
        <KuiCard className={cn(card, "gap-4")}>
          <div className="flex items-start justify-between gap-3">
            <KuiCardHeader>
              <KuiCardTitle>{drinkName}</KuiCardTitle>
              <KuiCardDescription>{about}</KuiCardDescription>
            </KuiCardHeader>
            <KuiBadge>New</KuiBadge>
          </div>
          <KuiRadioGroup aria-label="Size">
            {sizes.map(([name, price], index) => (
              <KuiSurface key={name} className="rounded-kui-md">
                <KuiLabel className="flex cursor-pointer items-center gap-2 px-3 py-2">
                  <KuiRadioButton name={`${id}-size`} checked={size === index} onChange={() => setSize(index)} />
                  {name}
                  <span className="ml-auto font-normal text-muted-foreground tabular-nums">{money(price + base)}</span>
                </KuiLabel>
              </KuiSurface>
            ))}
          </KuiRadioGroup>
          <KuiCardContent>
            {extras.map(([name, price], index) => (
              <div key={name} className="flex items-center justify-between">
                <KuiToggleRow label={name}>
                  <KuiCheckbox checked={picked[index]} onChange={() => setPicked(picked.map((on, at) => (at === index ? !on : on)))} />
                </KuiToggleRow>
                <KuiText muted className="tabular-nums">+{money(price)}</KuiText>
              </div>
            ))}
          </KuiCardContent>
          <div className="flex items-center gap-2">
            <KuiIconButton label="Fewer" variant="outline" disabled={count === 1} onClick={() => setCount(count - 1)}><Minus /></KuiIconButton>
            <KuiText variant="label" className="w-5 text-center tabular-nums">{count}</KuiText>
            <KuiIconButton label="More" variant="outline" disabled={count === 9} onClick={() => setCount(count + 1)}><Plus /></KuiIconButton>
            <KuiButton className="flex-1 tabular-nums" onClick={add}>Add {money(unit * count)}</KuiButton>
          </div>
        </KuiCard>

        <KuiCard className={cn(card, "h-full gap-4 @lg:row-span-2")}>
          <div className="flex items-start justify-between gap-3">
            <KuiCardHeader>
              <KuiCardTitle>Your order</KuiCardTitle>
              <KuiCardDescription>{stage === "placed" ? "Ready at 8:40." : "Pick up at the counter."}</KuiCardDescription>
            </KuiCardHeader>
            <KuiBadge variant={stage === "placed" ? "default" : "outline"}>{stage === "placed" ? "Paid" : "Draft"}</KuiBadge>
          </div>
          <KuiCardContent className="gap-3">
            {items.length === 0 ? <KuiText muted>Nothing here yet.</KuiText> : null}
            {items.map((item) => (
              <div key={item.name} className="flex justify-between gap-3">
                <div className="min-w-0">
                  <KuiText variant="label">{item.count} × {item.name}</KuiText>
                  <KuiText variant="caption" muted>{item.note}</KuiText>
                </div>
                <KuiText className="tabular-nums">{money(item.price * item.count)}</KuiText>
              </div>
            ))}
          </KuiCardContent>
          <KuiSeparator />
          <div className="flex flex-col gap-2">
            <KuiLabel htmlFor={`${id}-name`}>Name on the cup</KuiLabel>
            <KuiInput id={`${id}-name`} autoComplete="off" placeholder="Ada" />
          </div>
          <KuiToggleRow label="Text me when it is ready" className="w-full flex-row-reverse justify-between"><KuiSwitch defaultChecked /></KuiToggleRow>
          <KuiSeparator className="mt-auto" />
          <div className="flex items-baseline justify-between">
            <KuiText muted>Total</KuiText>
            <KuiText variant="title" className="tabular-nums">{money(subtotal)}</KuiText>
          </div>
          <KuiButton className="w-full" variant={stage === "placed" ? "secondary" : "default"} loading={stage === "sending"} disabled={items.length === 0} onClick={place}>
            {stage === "placed" ? "Start a new order" : stage === "sending" ? "Placing order" : "Place order"}
          </KuiButton>
        </KuiCard>

        <KuiCard className={cn(card, "gap-2")}>
          <KuiLabel htmlFor={`${id}-note`}>Note for the barista</KuiLabel>
          <KuiTextarea id={`${id}-note`} minLines={3} maxLines={3} placeholder="Extra hot, please" />
        </KuiCard>
      </div>
    </div>
  );
});
