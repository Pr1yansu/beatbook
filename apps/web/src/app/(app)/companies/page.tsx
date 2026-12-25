import type { Metadata } from "next";
import { WorkspaceList } from "@/features/workspaces/WorkspaceList";

export const metadata: Metadata = { title: "Companies" };

export default function CompaniesPage() {
  return <WorkspaceList />;
}
