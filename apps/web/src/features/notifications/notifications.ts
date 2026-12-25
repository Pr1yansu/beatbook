import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { IconName } from "@/components/Icon";
import { api } from "@/lib/api";

export type Kind =
  | "ORDER_PLACED"
  | "ORDER_CONFIRMED"
  | "ORDER_PACKED"
  | "SHOP_REPLIED"
  | "LEAD_GIVEN"
  | "LEAD_WON"
  | "CONFLICT_RAISED"
  | "CONFLICT_SETTLED"
  | "COMPANY_ASKED";

export type Notification = {
  id: string;
  kind: Kind;
  title: string;
  body: string;
  recordId: string;
  createdAt: string;
  readAt: string | null;
};

export type Latest = { unread: number; items: Notification[] };

const looks: Record<Kind, { icon: IconName; colour: string }> = {
  ORDER_PLACED: { icon: "orders", colour: "bg-sky text-on-sky" },
  ORDER_CONFIRMED: { icon: "check", colour: "bg-mint text-on-mint" },
  ORDER_PACKED: { icon: "products", colour: "bg-mint text-on-mint" },
  SHOP_REPLIED: { icon: "send", colour: "bg-mint text-on-mint" },
  LEAD_GIVEN: { icon: "pipeline", colour: "bg-violet text-on-violet" },
  LEAD_WON: { icon: "pipeline", colour: "bg-violet text-on-violet" },
  CONFLICT_RAISED: { icon: "conflict", colour: "bg-butter text-on-butter" },
  CONFLICT_SETTLED: { icon: "conflict", colour: "bg-butter text-on-butter" },
  COMPANY_ASKED: { icon: "companies", colour: "bg-sky text-on-sky" },
};

export const lookOf = (notification: Notification) => looks[notification.kind];

export function linkOf({ kind, recordId }: Notification) {
  switch (kind) {
    case "ORDER_PLACED":
      return "/orders";
    case "ORDER_CONFIRMED":
    case "ORDER_PACKED":
    case "SHOP_REPLIED":
      return `/customers/${recordId}`;
    case "CONFLICT_RAISED":
      return "/conflicts";
    case "CONFLICT_SETTLED":
      return "/customers";
    case "LEAD_GIVEN":
    case "LEAD_WON":
      return "/pipeline";
    case "COMPANY_ASKED":
      return "/requests";
  }
}

const queryKey = ["notifications"];

export function useNotifications() {
  return useQuery({
    queryKey,
    queryFn: () => api<Latest>("/notifications"),
    refetchInterval: 15_000,
    // Desktop alerts are for people who are looking at something else.
    refetchIntervalInBackground: true,
  });
}

export function useMarkRead() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (newest: Notification) => api<void>("/notifications/read", "PUT", { upTo: newest.createdAt }),
    onSettled: () => queryClient.invalidateQueries({ queryKey }),
  });
}
