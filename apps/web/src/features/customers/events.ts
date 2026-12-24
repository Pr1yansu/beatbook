import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useCustomerOrders, type Order } from "@/features/orders/orders";
import { api } from "@/lib/api";

export type Visit = {
  id: string;
  repName: string;
  checkedInAt: string;
  outcome: "ORDERED" | "CLOSED" | "NO_NEED";
  note: string | null;
};

export type Message = {
  id: string;
  direction: "OUT" | "IN";
  body: string;
  status: "QUEUED" | "SENT" | "DELIVERED" | "READ" | "FAILED" | "RECEIVED";
  createdAt: string;
};

type Thread = { messages: Message[]; canReply: boolean };

export type TimelineEntry =
  | { type: "visit"; at: string; visit: Visit }
  | { type: "order"; at: string; order: Order }
  | { type: "message"; at: string; message: Message };

/** Everything that happened with one shop, latest first. */
export function useTimeline(customerId: string) {
  const visits = useQuery({
    queryKey: ["visits", customerId],
    queryFn: () => api<Visit[]>(`/visits?${new URLSearchParams({ customerId })}`),
  });
  const orders = useCustomerOrders(customerId);
  const thread = useQuery({
    queryKey: ["messages", customerId],
    queryFn: () => api<Thread>(`/customers/${customerId}/messages`),
    refetchInterval: 5_000,
  });

  const entries: TimelineEntry[] = [
    ...(visits.data ?? []).map((visit) => ({ type: "visit" as const, at: visit.checkedInAt, visit })),
    ...(orders.data ?? []).map((order) => ({ type: "order" as const, at: order.placedAt, order })),
    ...(thread.data?.messages ?? []).map((message) => ({ type: "message" as const, at: message.createdAt, message })),
  ];
  return {
    entries: entries.sort((a, b) => Date.parse(b.at) - Date.parse(a.at)),
    canReply: thread.data?.canReply ?? false,
    loading: visits.isPending || orders.isPending || thread.isPending,
    error: visits.error ?? orders.error ?? thread.error,
  };
}

export function useReply(customerId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (text: string) => api<Message>(`/customers/${customerId}/messages`, "POST", { text }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["messages", customerId] }),
  });
}
