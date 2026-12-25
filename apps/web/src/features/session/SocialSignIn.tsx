"use client";

import { ProviderSign, providerNames, useProviders } from "./providers";

/** The other ways to sign in. The PIN works without them, so nothing waits for this list. */
export function SocialSignIn() {
  const { data = [] } = useProviders();
  if (data.length === 0) {
    return null;
  }
  return (
    <div className="mt-7">
      <p className="mb-4 flex items-center gap-4 text-muted before:h-px before:flex-1 before:bg-quiet after:h-px after:flex-1 after:bg-quiet">
        or continue with
      </p>
      <ul className="grid gap-2.5 sm:grid-cols-3">
        {data.map((provider) => (
          <li key={provider}>
            {/* A plain link, because the browser leaves this app here. */}
            <a
              href={`/api/session/social/${provider}`}
              className="flex min-h-13 items-center justify-center gap-2.5 rounded-full border border-[#c4ccd6] px-4 font-semibold transition-colors hover:bg-surface"
            >
              <ProviderSign provider={provider} />
              {providerNames[provider]}
            </a>
          </li>
        ))}
      </ul>
    </div>
  );
}
