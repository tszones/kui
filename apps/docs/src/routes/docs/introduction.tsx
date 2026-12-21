import { createFileRoute } from "@tanstack/react-router";
import { IntroductionDoc } from "@/components/introduction-doc";

export const Route = createFileRoute("/docs/introduction")({
  head: () => ({
    meta: [{ title: "Introduction · Kotlin UI" }],
  }),
  component: IntroductionDoc,
});
