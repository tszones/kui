export type Item = {
  sku: string;
  name: string;
  expected: number;
  quantity: string;
  reason: string;
};

export type Task = {
  id: string;
  name: string;
  stage: "count" | "review" | "complete";
  items: Item[];
};

export const samples: Task[] = [
  {
    id: "A12",
    name: "Stationery",
    stage: "count",
    items: [
      { sku: "NB-18", name: "Grid notebook", expected: 12, quantity: "10", reason: "" },
      { sku: "PN-42", name: "Ink pen", expected: 24, quantity: "25", reason: "" },
      { sku: "RL-30", name: "Steel ruler", expected: 8, quantity: "8", reason: "" },
    ],
  },
  {
    id: "B04",
    name: "Mailroom",
    stage: "count",
    items: [
      { sku: "BX-16", name: "Parcel box", expected: 16, quantity: "", reason: "" },
      { sku: "TP-29", name: "Paper tape", expected: 6, quantity: "", reason: "" },
      { sku: "EN-50", name: "Kraft envelope", expected: 50, quantity: "", reason: "" },
    ],
  },
];

// Keep the original text until it passes validation. An empty shelf and an empty field mean different things.
export function quantity(value: string) {
  return /^\d{1,4}$/.test(value) ? Number(value) : null;
}

export function difference(item: Item) {
  const count = quantity(item.quantity);
  return count === null ? null : count - item.expected;
}

export function needsReason(item: Item) {
  return !!difference(item) && !item.reason.trim();
}

export type Action =
  | { type: "quantity"; sku: string; value: string }
  | { type: "reason"; sku: string; value: string }
  | { type: "review" | "edit" | "submit" };

export function update(task: Task, action: Action): Task {
  if (task.stage === "complete") return task;
  switch (action.type) {
    case "quantity":
      if (task.stage !== "count") return task;
      return {
        ...task,
        items: task.items.map((item) => item.sku === action.sku ? { ...item, quantity: action.value, reason: "" } : item),
      };
    case "reason":
      if (task.stage !== "review") return task;
      return {
        ...task,
        items: task.items.map((item) => item.sku === action.sku ? { ...item, reason: action.value } : item),
      };
    case "edit":
      return { ...task, stage: "count" };
    case "review":
      return task.items.some((item) => quantity(item.quantity) === null) ? task : { ...task, stage: "review" };
    case "submit":
      if (task.stage !== "review" || task.items.some((item) => quantity(item.quantity) === null || needsReason(item))) return task;
      return { ...task, stage: "complete" };
  }
}
