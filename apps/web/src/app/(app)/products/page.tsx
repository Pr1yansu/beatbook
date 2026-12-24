import type { Metadata } from "next";
import { ProductGrid } from "@/features/products/ProductGrid";

export const metadata: Metadata = { title: "Products" };

export default function ProductsPage() {
  return <ProductGrid />;
}
