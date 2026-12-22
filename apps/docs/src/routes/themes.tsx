import { createFileRoute, redirect } from "@tanstack/react-router";

/** The theme file and the CLI link here. */
export const Route = createFileRoute("/themes")({
  beforeLoad: () => {
    throw redirect({ to: "/docs/$", params: { _splat: "theming" }, hash: "choose-a-theme", statusCode: 302 });
  },
});
