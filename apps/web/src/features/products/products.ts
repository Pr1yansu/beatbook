import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Category = "OIL" | "PULSES" | "SOAP";

export type Product = {
  id: string;
  name: string;
  pack: string;
  category: Category;
  pricePaise: number;
  stock: number;
};

export type NewProduct = Omit<Product, "id">;

export const categoryNames: Record<Category, string> = { OIL: "Oil", PULSES: "Pulses", SOAP: "Soap" };

export function useProducts() {
  return useQuery({ queryKey: ["products"], queryFn: () => api<Product[]>("/products"), refetchInterval: 30_000 });
}

export type ProductChange =
  | { type: "add"; product: NewProduct }
  | { type: "price"; id: string; pricePaise: number }
  | { type: "delivery"; id: string; quantity: number };

export function useChangeProduct() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (change: ProductChange) => {
      switch (change.type) {
        case "add":
          return api<Product>("/products", "POST", change.product);
        case "price":
          return api<Product>(`/products/${change.id}/price`, "PUT", { pricePaise: change.pricePaise });
        case "delivery":
          return api<Product>(`/products/${change.id}/deliveries`, "POST", { quantity: change.quantity });
      }
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["products"] }),
  });
}

/** "142.50" → 14250. Rounded, because 142.35 * 100 is not a whole number to a computer. */
export const toPaise = (rupees: FormDataEntryValue | null) => Math.round(Number(rupees) * 100);
