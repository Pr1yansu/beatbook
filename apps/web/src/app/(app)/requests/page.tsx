import type { Metadata } from "next";
import { RequestList } from "@/features/requests/RequestList";

export const metadata: Metadata = { title: "Requests" };

export default function RequestsPage() {
  return <RequestList />;
}
