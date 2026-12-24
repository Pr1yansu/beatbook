import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { TagLook } from "@/components/Tag";
import { api } from "@/lib/api";

export type OrderStatus = "NEW" | "CONFIRMED" | "PACKED";

export type OrderLine = {
  productId: string;
  productName: string;
  pricePaise: number;
  quantity: number;
  totalPaise: number;
};

export type Order = {
  id: string;
  customerId: string;
  placedAt: string;
  status: OrderStatus;
  totalPaise: number;
  lines: OrderLine[];
};

export type OrderSummary = Order & { customerName: string; repName: string; receivedAt: string };

export const statuses: Record<OrderStatus, { name: string; look: TagLook }> = {
  NEW: { name: "New", look: "sky" },
  CONFIRMED: { name: "Confirmed", look: "mint" },
  PACKED: { name: "Packed", look: "violet" },
};

export const itemCount = (order: Order) => order.lines.reduce((total, line) => total + line.quantity, 0);

/** The latest hundred. Phones send orders all day, so this keeps itself up to date. */
export function useLatestOrders() {
  return useQuery({
    queryKey: ["orders", "latest"],
    queryFn: () => api<OrderSummary[]>("/orders/latest"),
    refetchInterval: 15_000,
  });
}

export function useCustomerOrders(customerId: string) {
  return useQuery({
    queryKey: ["orders", "customer", customerId],
    queryFn: () => api<Order[]>(`/orders?${new URLSearchParams({ customerId })}`),
  });
}

export function useMoveOrder() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, status }: { id: string; status: OrderStatus }) =>
      api<Order>(`/orders/${id}/status`, "PUT", { status }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["orders"] }),
  });
}
