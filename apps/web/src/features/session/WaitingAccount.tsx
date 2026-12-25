"use client";

import { useRouter } from "next/navigation";
import { Notice } from "@/components/Notice";
import { api } from "@/lib/api";
import { type Provider, providerNames } from "./providers";

/** Says whose account the next step connects. On a shared computer it may be somebody else's. */
type Props = { provider: string; label: string; registering?: boolean };

export function WaitingAccount({ provider, label, registering = false }: Props) {
  const router = useRouter();
  const name = providerNames[provider as Provider] ?? provider;
  const forget = () => api<void>("/session/social", "DELETE").then(() => router.refresh());
  return (
    <div className="mb-6">
      <Notice look="info" action={{ label: "Don't connect it", onClick: () => void forget() }}>
        {registering
          ? `You register with ${label} (${name}). Once your company is approved, ${name} is enough to sign in.`
          : `Sign in once with your number and PIN to connect ${label} (${name}). After that, ${name} is enough.`}
      </Notice>
    </div>
  );
}
