import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Fault = "NEVER_ARRIVES" | "REPLY_LOST" | "CUT_OFF" | "SENT_TWICE" | "LATE_COPY";

/** Written by apps/chaos, and passed on by the API unchanged. */
export type Report = {
  seed: number;
  passed: boolean;
  phones: number;
  made: number;
  saved: number;
  outOfStock: number;
  lost: number;
  doubled: number;
  oversold: number;
  seconds: number;
  medianMillis: number;
  p95Millis: number;
  faults: Partial<Record<Fault, number>>;
  wrongClocks: number;
  savedPerSecond: number[];
  outages: { from: number; until: number }[];
  events: { second: number; type: "CLOCK" | "KILLED" | "RESTARTED"; detail: string }[];
  problems: string[];
  setup: string;
};

export type Run = { id: string; ranAt: string; report: Report };

export const faultNames: Record<Fault, string> = {
  NEVER_ARRIVES: "Request never arrived",
  REPLY_LOST: "Saved, but the reply got lost",
  CUT_OFF: "Cut off halfway",
  SENT_TWICE: "Sent twice at once",
  LATE_COPY: "Old copy arrived late",
};

export function useRuns() {
  return useQuery({ queryKey: ["chaos"], queryFn: () => api<Run[]>("/chaos/runs") });
}
