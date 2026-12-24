import type { Metadata } from "next";
import { Board } from "@/features/pipeline/Board";

export const metadata: Metadata = { title: "Pipeline" };

export default function PipelinePage() {
  return <Board />;
}
