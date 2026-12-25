import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Company = {
  name: string;
  since: string;
  people: number;
  working: number;
  shops: number;
  orders: number;
  salesPaise: number;
  lastSeen: string | null;
};

export type Health = {
  phones: number;
  operations: number;
  refused: number;
  conflicts: number;
  conflictsOpen: number;
  messages: number;
  messagesFailed: number;
};

export type PlatformReport = {
  days: { day: string; orders: number; salesPaise: number; visits: number; people: number }[];
  previous: { orders: number; salesPaise: number; visits: number };
  companies: Company[];
  health: Health;
};

export function usePlatform(days: number) {
  return useQuery({ queryKey: ["platform", days], queryFn: () => api<PlatformReport>(`/platform/report?days=${days}`) });
}
