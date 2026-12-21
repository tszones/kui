import { createFileRoute, Outlet } from "@tanstack/react-router";
import { DocsSidebar } from "@/components/docs-sidebar";

export const Route = createFileRoute("/docs")({
  component: DocsLayout,
});

function DocsLayout() {
  return (
    <div className="md:grid md:grid-cols-[15rem_minmax(0,1fr)]">
      <DocsSidebar />
      <div className="min-w-0">
        <Outlet />
      </div>
    </div>
  );
}
