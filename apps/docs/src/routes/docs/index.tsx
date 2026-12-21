import { createFileRoute } from "@tanstack/react-router";
import { IntroductionDoc } from "@/components/introduction-doc";

export const Route = createFileRoute("/docs/")({
  head: () => ({
    meta: [
      { title: "Introduction · Kotlin UI" },
      { name: "description", content: "What Kotlin UI is, and what the v0.1 scaffold actually contains." },
    ],
  }),
  component: IntroductionDoc,
});
