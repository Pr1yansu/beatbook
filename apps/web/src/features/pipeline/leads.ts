import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Stage = "NEW" | "CONTACTED" | "QUOTED" | "WON" | "LOST";

export type Lead = {
  id: string;
  name: string;
  phone: string | null;
  valueRupees: number;
  note: string | null;
  stage: Stage;
  /** Where the API will let this lead go from here. */
  nextStages: Stage[];
  stageChangedAt: string;
  ownerId: string;
  ownerName: string;
  /** Sent back with every change, so the API can spot that someone else got there first. */
  version: number;
  /** Set only in the browser, while a move is on its way to the API. */
  saving?: boolean;
};

export type LeadDetails = {
  name: string;
  phone: string | null;
  valueRupees: number;
  note: string | null;
  ownerId: string | null;
};

export type HistoryEntry = { from: Stage | null; to: Stage; by: string; at: string };

export type Rep = { id: string; name: string; area: string | null };

export const stageNames: Record<Stage, string> = {
  NEW: "New",
  CONTACTED: "Contacted",
  QUOTED: "Quoted",
  WON: "Won",
  LOST: "Lost",
};

const BOARD = ["leads"];

export function useLeads() {
  return useQuery({ queryKey: BOARD, queryFn: () => api<Lead[]>("/leads"), refetchInterval: 30_000 });
}

export function useHistory(lead: Lead) {
  return useQuery({
    queryKey: ["lead-history", lead.id, lead.version],
    queryFn: () => api<HistoryEntry[]>(`/leads/${lead.id}/history`),
  });
}

export function useReps(enabled: boolean) {
  return useQuery({ queryKey: ["reps"], queryFn: () => api<Rep[]>("/reps"), enabled });
}

export function useSaveLead(existing?: Lead) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (details: LeadDetails) =>
      existing
        ? api<Lead>(`/leads/${existing.id}`, "PUT", { ...details, version: existing.version })
        : api<Lead>("/leads", "POST", details),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: BOARD }),
  });
}

/** Moves the card at once, then puts it back if the API refuses. */
export function useMoveLead() {
  const queryClient = useQueryClient();

  function replace(lead: Lead) {
    queryClient.setQueryData<Lead[]>(BOARD, (leads) => leads?.map((other) => (other.id === lead.id ? lead : other)));
  }

  return useMutation({
    mutationFn: ({ lead, to }: { lead: Lead; to: Stage }) =>
      api<Lead>(`/leads/${lead.id}/stage`, "PUT", { stage: to, version: lead.version }),
    onMutate: async ({ lead, to }) => {
      await queryClient.cancelQueries({ queryKey: BOARD });
      replace({ ...lead, stage: to, stageChangedAt: new Date().toISOString(), saving: true });
    },
    onError: (_error, { lead }) => replace(lead),
    onSuccess: (moved) => {
      replace(moved);
      if (moved.stage === "WON") {
        queryClient.invalidateQueries({ queryKey: ["customers"] });
      }
    },
    onSettled: () => {
      // With another card still on its way, a reload now would briefly put that card back.
      if (queryClient.isMutating() === 1) {
        return queryClient.invalidateQueries({ queryKey: BOARD });
      }
    },
  });
}
