import type { Metadata } from "next";
import { ConflictList } from "@/features/conflicts/ConflictList";

export const metadata: Metadata = { title: "Conflicts" };

export default function ConflictsPage() {
  return <ConflictList />;
}
