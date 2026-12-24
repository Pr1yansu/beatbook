import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { Role, User } from "@/features/session/session";
import { api } from "@/lib/api";

export type Person = User & { active: boolean };

export type NewPerson = { name: string; phone: string; role: Role; area: string | null; pin: string };

export function usePeople() {
  return useQuery({ queryKey: ["people"], queryFn: () => api<Person[]>("/people") });
}

export function useAddPerson() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (person: NewPerson) => api<Person>("/people", "POST", person),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["people"] }),
  });
}

export function useSetActive() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) =>
      api<Person>(`/people/${id}/active`, "PUT", { active }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["people"] }),
  });
}
