import { keepPreviousData, useInfiniteQuery, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Customer = {
  id: string;
  name: string;
  ownerName: string | null;
  phone: string | null;
  address: string | null;
  area: string | null;
  version: number;
};

export type CustomerInput = Omit<Customer, "id" | "version">;

type Page = { items: Customer[]; total: number; hasMore: boolean };

export function useCustomers(name: string) {
  return useInfiniteQuery({
    queryKey: ["customers", name],
    queryFn: ({ pageParam }) => api<Page>(`/customers?${new URLSearchParams({ name, page: String(pageParam) })}`),
    initialPageParam: 0,
    getNextPageParam: (last, pages) => (last.hasMore ? pages.length : undefined),
    placeholderData: keepPreviousData,
  });
}

export function useCustomer(id: string) {
  return useQuery({ queryKey: ["customer", id], queryFn: () => api<Customer>(`/customers/${id}`) });
}

export function useSaveCustomer(existing?: Customer) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (input: CustomerInput) =>
      existing
        ? api<Customer>(`/customers/${existing.id}`, "PUT", { ...input, version: existing.version })
        : api<Customer>("/customers", "POST", input),
    onSuccess: (saved) => {
      queryClient.setQueryData(["customer", saved.id], saved);
      return queryClient.invalidateQueries({ queryKey: ["customers"] });
    },
  });
}
