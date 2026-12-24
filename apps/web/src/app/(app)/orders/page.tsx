import type { Metadata } from "next";
import { OrderDesk } from "@/features/orders/OrderDesk";

export const metadata: Metadata = { title: "Orders" };

export default function OrdersPage() {
  return <OrderDesk />;
}
