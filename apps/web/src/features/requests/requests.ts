import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { Provider } from "@/features/session/providers";
import { api } from "@/lib/api";

/** A company that wants to join. */
export type Request = {
  id: string;
  company: string;
  person: string;
  phone: string;
  provider: Uppercase<Provider> | null;
  label: string | null;
  status: "WAITING" | "APPROVED" | "DECLINED";
  createdAt: string;
  decidedAt: string | null;
  phoneTaken: boolean;
};

const queryKey = ["requests"];

export function useRequests() {
  return useQuery({ queryKey, queryFn: () => api<Request[]>("/platform/requests"), refetchInterval: 30_000 });
}

/** How many companies hope for an answer. */
export const useWaiting = () => useRequests().data?.filter((request) => request.status === "WAITING").length ?? 0;

export function useDecide() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ request, decision }: { request: Request; decision: "approve" | "decline" }) =>
      api<void>(`/platform/requests/${request.id}/${decision}`, "POST"),
    onSettled: () =>
      Promise.all([queryClient.invalidateQueries({ queryKey }), queryClient.invalidateQueries({ queryKey: ["workspaces"] })]),
  });
}

/** Beatbook can't write to somebody who has no account, but whoever approves them can. */
export function whatsAppLink({ person, phone, company }: Request) {
  const text = `Hello ${person}, ${company} is approved. You can sign in to Beatbook now: ${window.location.origin}/login`;
  return `https://wa.me/91${phone}?text=${encodeURIComponent(text)}`;
}
