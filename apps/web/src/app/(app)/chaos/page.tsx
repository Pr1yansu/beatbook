import type { Metadata } from "next";
import { ChaosLab } from "@/features/chaos/ChaosLab";

export const metadata: Metadata = { title: "Chaos lab" };

export default function ChaoslabPage() {
  return <ChaosLab />;
}
