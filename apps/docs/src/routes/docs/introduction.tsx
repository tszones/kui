import { createFileRoute, redirect } from "@tanstack/react-router";

export const Route = createFileRoute("/docs/introduction")({
  beforeLoad: () => {
    throw redirect({ to: "/docs/$", params: { _splat: "" }, statusCode: 301 });
  },
});
