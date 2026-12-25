"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/Button";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { api } from "@/lib/api";
import { useMe } from "./session";
import { ProviderSign, type Provider, providerNames, socialProblem, useProviders } from "./providers";

type Connected = { provider: Provider; label: string };

const key = ["accounts"];

/**
 * Where somebody connects the accounts they want to sign in with.
 *
 * @param added an account that was connected on the sign-in page, because they were signed in all the time
 */
export function Account({ problem, added }: { problem?: string; added?: string }) {
  const me = useMe();
  const queryClient = useQueryClient();
  const providers = useProviders();
  const connected = useQuery({ queryKey: key, queryFn: () => api<Connected[]>("/me/accounts") });
  const disconnect = useMutation({
    mutationFn: (provider: Provider) => api<Connected[]>(`/me/accounts/${provider}`, "DELETE"),
    onSuccess: (left) => queryClient.setQueryData(key, left),
  });
  const isNew = connected.data?.findLast((one) => one.provider === added);
  const message = disconnect.error?.message ?? socialProblem(problem);

  if (me.data?.shared) {
    return (
      <div className="grid max-w-3xl grid-cols-1 gap-5">
        <PageTitle title="How you sign in">This is a demo, and its PINs are public.</PageTitle>
        <Notice look="info">{socialProblem("shared")} To use your own, sign out and register your company.</Notice>
      </div>
    );
  }
  return (
    <div className="grid max-w-3xl grid-cols-1 gap-5">
      <PageTitle title="How you sign in">Your mobile number and PIN always work. You can add these to them.</PageTitle>
      {message && <Notice>{message}</Notice>}
      {isNew && me.data && (
        <Notice look="info">
          {isNew.label} now belongs to {me.data.name}. From now on, {providerNames[isNew.provider]} is enough to sign in.
        </Notice>
      )}
      <QueryStatus query={connected} />
      {providers.data?.length === 0 && <p className="text-muted">Nothing else is set up on this server.</p>}
      {connected.data && providers.data && providers.data.length > 0 && (
        <ul className="grid grid-cols-1 gap-1 rounded-[36px] bg-white p-3">
          {providers.data.map((provider) => {
            const labels = connected.data.filter((one) => one.provider === provider).map((one) => one.label);
            return (
              <li key={provider} className="flex flex-wrap items-center gap-x-4 gap-y-2 rounded-2xl bg-row px-5 py-3">
                <ProviderSign provider={provider} />
                <span className="min-w-0 flex-1">
                  <span className="block font-semibold">{providerNames[provider]}</span>
                  <span className="block text-muted wrap-anywhere">{labels.join(", ") || "Not connected"}</span>
                </span>
                {labels.length > 0 ? (
                  <Button look="quiet" disabled={disconnect.isPending} onClick={() => disconnect.mutate(provider)}>
                    Disconnect<span className="sr-only"> {providerNames[provider]}</span>
                  </Button>
                ) : (
                  <a
                    href={`/api/session/social/${provider}?from=account`}
                    className="grid min-h-12 place-items-center rounded-full bg-primary px-6 font-semibold text-white transition-colors hover:bg-primary-dark"
                  >
                    <span>
                      Connect<span className="sr-only"> {providerNames[provider]}</span>
                    </span>
                  </a>
                )}
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
