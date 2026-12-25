"use client";

import { ProviderSign, providerNames, useProviders } from "./providers";

const rule =
  "flex items-center gap-4 text-muted before:h-px before:flex-1 before:bg-quiet after:h-px after:flex-1 after:bg-quiet";

/** The other ways to sign in. The PIN works without them, so nothing waits for this list. */
export function SocialSignIn() {
  const { data = [] } = useProviders();
  if (data.length === 0) {
    return null;
  }
  return (
    <div className="mt-7 grid gap-4">
      <p className={rule}>or continue with</p>
      <ProviderLinks from="login" />
    </div>
  );
}

/** Comes before the form, because leaving a form that is filled in would empty it. */
export function SocialRegister() {
  const { data, isPending } = useProviders();
  if (!isPending && !data?.length) {
    return null;
  }
  return (
    <div className="mb-7 grid gap-6">
      <ProviderLinks from="register" />
      <p className={rule}>or only with a number and PIN</p>
    </div>
  );
}

function ProviderLinks({ from }: { from: "login" | "register" }) {
  const { data } = useProviders();
  return (
    <ul className="grid gap-2.5 sm:grid-cols-3">
      {/* Keeps the place free, so the form does not jump when the list arrives. */}
      {!data && [1, 2, 3].map((place) => <li key={place} aria-hidden className="min-h-13 rounded-full bg-surface" />)}
      {data?.map((provider) => (
        <li key={provider}>
          {/* A plain link, because the browser leaves this app here. */}
          <a
            href={`/api/session/social/${provider}?from=${from}`}
            className="flex min-h-13 items-center justify-center gap-2.5 rounded-full border border-[#c4ccd6] px-4 font-semibold transition-colors hover:bg-surface"
          >
            <ProviderSign provider={provider} />
            {providerNames[provider]}
          </a>
        </li>
      ))}
    </ul>
  );
}
