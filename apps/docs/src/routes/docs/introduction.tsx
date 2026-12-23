import { createFileRoute, redirect } from "@tanstack/react-router";

export const Route = createFileRoute("/docs/introduction")({
  beforeLoad: ({ location }) => {
    // The page became `/docs`. Keep the query, so campaign links to the old address still say where they came from.
    throw redirect({ to: "/docs/$", params: { _splat: "" }, search: location.search, statusCode: 301 });
  },
});
