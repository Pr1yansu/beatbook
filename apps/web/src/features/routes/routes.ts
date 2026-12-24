import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Stop = { id: string; name: string; address: string | null; area: string | null };

export const weekdays = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];

const path = (repId: string, weekday: number) => `/reps/${repId}/route/${weekday}`;

/** Days count from 1 for Monday, as in the API. */
export const todaysWeekday = () => new Date().getDay() || 7;

export function useRoute(repId: string, weekday: number) {
  return useQuery({ queryKey: ["route", repId, weekday], queryFn: () => api<Stop[]>(path(repId, weekday)) });
}

export function useSaveRoute(repId: string, weekday: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (stops: Stop[]) =>
      api<Stop[]>(path(repId, weekday), "PUT", { customerIds: stops.map((stop) => stop.id) }),
    onSuccess: (saved) => queryClient.setQueryData(["route", repId, weekday], saved),
  });
}
