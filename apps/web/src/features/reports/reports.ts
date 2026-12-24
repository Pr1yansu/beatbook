import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type RepToday = {
  id: string;
  name: string;
  area: string | null;
  done: number;
  planned: number;
  orders: number;
  orderedPaise: number;
  /** When their phone last caught up. */
  syncedAt: string | null;
};

export type VisitToday = {
  id: string;
  customerId: string;
  customerName: string;
  repName: string;
  checkedInAt: string;
  outcome: "ORDERED" | "CLOSED" | "NO_NEED";
  latitude: number | null;
  longitude: number | null;
};

export type Total = { name: string; totalPaise: number };

type Today = { reps: RepToday[]; visits: VisitToday[] };

type Sales = {
  days: { day: string; totalPaise: number; orders: number }[];
  /** The same number of days before these. */
  previousTotalPaise: number;
  products: Total[];
  reps: Total[];
};

export function useToday() {
  return useQuery({ queryKey: ["reports", "today"], queryFn: () => api<Today>("/reports/today"), refetchInterval: 15_000 });
}

export function useSales(days: number) {
  return useQuery({ queryKey: ["reports", "sales", days], queryFn: () => api<Sales>(`/reports/sales?days=${days}`) });
}
