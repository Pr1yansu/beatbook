import type { Metadata } from "next";
import { Account } from "@/features/session/Account";

export const metadata: Metadata = { title: "How you sign in" };

export default async function AccountPage({ searchParams }: PageProps<"/account">) {
  const { problem, connected } = await searchParams;
  return <Account problem={typeof problem === "string" ? problem : undefined} added={typeof connected === "string" ? connected : undefined} />;
}
