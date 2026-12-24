import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";
import { phoneNumber, rupees } from "@/lib/format";

export type Conflict = {
  id: string;
  recordType: "CUSTOMER" | "LEAD";
  recordId: string;
  recordName: string;
  field: string;
  officeValue: string | null;
  repValue: string | null;
  repName: string;
  createdAt: string;
};

const fieldNames: Record<string, string> = {
  name: "name",
  ownerName: "owner's name",
  phone: "phone number",
  address: "address",
  area: "area",
  note: "note",
  valueRupees: "expected value",
};

export const fieldName = (conflict: Conflict) => fieldNames[conflict.field] ?? conflict.field;

export function shownValue(conflict: Conflict, value: string | null) {
  if (!value) return "Nothing";
  if (conflict.field === "phone") return phoneNumber(value);
  if (conflict.field === "valueRupees") return rupees(Number(value));
  return value;
}

export function useConflicts() {
  return useQuery({
    queryKey: ["conflicts"],
    queryFn: () => api<Conflict[]>("/conflicts"),
    refetchInterval: 15_000,
  });
}

export function useSettleConflict() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ conflict, keep }: { conflict: Conflict; keep: "REP" | "OFFICE" }) =>
      api<void>(`/conflicts/${conflict.id}/choice`, "PUT", { keep }),
    // The choice may have changed a customer or a lead, so everything on screen is asked for again.
    onSettled: () => queryClient.invalidateQueries(),
  });
}
