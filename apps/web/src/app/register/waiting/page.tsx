import type { Metadata } from "next";
import { Progress } from "@/features/register/Progress";
import { readNumber } from "@/server/session";

export const metadata: Metadata = { title: "Your registration" };

export default async function WaitingPage() {
  return <Progress number={await readNumber()} />;
}
