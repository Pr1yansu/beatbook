import type { Metadata } from "next";
import { TodayOverview } from "@/features/reports/TodayOverview";

export const metadata: Metadata = { title: "Today" };

export default function TodayPage() {
  return <TodayOverview />;
}
