import type { Metadata } from "next";
import { Welcome } from "@/features/welcome/Welcome";

export const metadata: Metadata = {
  title: { absolute: "Beatbook: field sales that works without signal" },
  description:
    "A CRM for distributors. Sales reps take orders on their phone with or without signal, and the office gets each one exactly once.",
  alternates: { canonical: "/" },
};

/** What visitors find at "/". See proxy.ts. */
export default function WelcomePage() {
  return <Welcome />;
}
