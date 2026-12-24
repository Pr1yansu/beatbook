import type { Metadata } from "next";
import { CustomerDetails } from "@/features/customers/CustomerDetails";

export const metadata: Metadata = { title: "Customer" };

export default async function CustomerPage({ params }: PageProps<"/customers/[id]">) {
  const { id } = await params;
  return <CustomerDetails id={id} />;
}
