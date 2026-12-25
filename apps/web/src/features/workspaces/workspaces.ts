import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";

/** One company that works with Beatbook, as whoever runs Beatbook sees it. */
export type Workspace = {
  id: string;
  name: string;
  since: string;
  pausedAt: string | null;
  demo: boolean;
  /** The company of whoever is asking. */
  own: boolean;
  admin: string | null;
  adminPhone: string | null;
  people: number;
  shops: number;
  lastSeen: string | null;
};

const queryKey = ["workspaces"];

export const useWorkspaces = () => useQuery({ queryKey, queryFn: () => api<Workspace[]>("/platform/companies") });

export function usePause() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ workspace, pause }: { workspace: Workspace; pause: boolean }) =>
      api<void>(`/platform/companies/${workspace.id}/${pause ? "pause" : "reopen"}`, "POST"),
    onSettled: () => queryClient.invalidateQueries({ queryKey }),
  });
}

export function useRenameCompany() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (name: string) => api<void>("/company", "PUT", { name }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["me"] }),
  });
}
