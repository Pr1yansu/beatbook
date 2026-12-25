import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type NewCompany = { company: string; name: string; phone: string; pin: string };

type Progress = { company: string; status: "WAITING" | "APPROVED" | "DECLINED"; provider: string | null };

const queryKey = ["registration"];

/** Answers whether the company is open already. Only the owner's own one is. */
export function useRegister() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (company: NewCompany) => api<{ open: boolean }>("/session/register", "POST", company),
    onSuccess: () => queryClient.clear(),
  });
}

/** Asks again while somebody has to decide. Null when nothing was registered in this browser. */
export function useProgress() {
  return useQuery({
    queryKey,
    queryFn: () => api<Progress | null>("/session/register"),
    refetchInterval: ({ state }) => (state.data?.status === "WAITING" ? 15_000 : false),
  });
}
