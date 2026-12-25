import type { Metadata } from "next";
import { OpenDemo } from "@/features/demo/OpenDemo";
import { readSession } from "@/server/session";

export const metadata: Metadata = {
  title: "Demo",
  description: "Look around in Beatbook as the admin, manager or office of a distributor. No account needed.",
};

/** A link anybody can share. It opens the demo by itself. */
export default async function DemoPage() {
  const { refreshToken } = await readSession();
  return <OpenDemo signedIn={refreshToken !== undefined} />;
}
