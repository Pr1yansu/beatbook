import type { Metadata } from "next";
import { RoutePlanner } from "@/features/routes/RoutePlanner";

export const metadata: Metadata = { title: "Routes" };

export default function RoutesPage() {
  return <RoutePlanner />;
}
