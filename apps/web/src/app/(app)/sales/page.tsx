import type { Metadata } from "next";
import { SalesOverview } from "@/features/reports/SalesOverview";

export const metadata: Metadata = { title: "Sales" };

export default function SalesPage() {
  return <SalesOverview />;
}
