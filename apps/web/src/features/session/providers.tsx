import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Provider = "google" | "github" | "facebook";

export const providerNames: Record<Provider, string> = { google: "Google", github: "GitHub", facebook: "Facebook" };

export const useProviders = () =>
  useQuery({ queryKey: ["providers"], queryFn: () => api<Provider[]>("/session/social"), staleTime: Infinity });

const problems: Record<string, string> = {
  cancelled: "You did not finish signing in there. Try again, or use your number and PIN.",
  taken: "That account is already connected to somebody else.",
  shared: "Everybody who tries Beatbook signs in as this person, so your own account can't be connected here.",
  paused: "Your company is paused, so nobody can sign in. Nothing is lost. Ask whoever runs Beatbook.",
  failed: "That did not work. Try again, or use your number and PIN.",
};

export const socialProblem = (code: string | undefined) => (code ? (problems[code] ?? problems.failed) : null);

/** The companies' own signs in their own colours, as their rules ask. */
export function ProviderSign({ provider }: { provider: Provider }) {
  return (
    <svg viewBox="0 0 24 24" width={20} height={20} aria-hidden="true" className="shrink-0">
      {signs[provider]}
    </svg>
  );
}

const signs: Record<Provider, React.ReactNode> = {
  google: (
    <>
      <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92a5.06 5.06 0 0 1-2.2 3.32v2.77h3.57c2.08-1.92 3.27-4.74 3.27-8.1Z" />
      <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84A11 11 0 0 0 12 23Z" />
      <path fill="#FBBC05" d="M5.84 14.09a6.6 6.6 0 0 1 0-4.18V7.07H2.18a11 11 0 0 0 0 9.86l3.66-2.84Z" />
      <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15A10.96 10.96 0 0 0 2.18 7.07l3.66 2.84C6.71 7.31 9.14 5.38 12 5.38Z" />
    </>
  ),
  github: (
    <path
      fill="#1f2328"
      d="M12 .5a11.5 11.5 0 0 0-3.64 22.41c.58.1.79-.25.79-.55v-2.15c-3.2.7-3.87-1.36-3.87-1.36-.53-1.33-1.28-1.69-1.28-1.69-1.05-.71.08-.7.08-.7 1.16.08 1.77 1.19 1.77 1.19 1.03 1.77 2.7 1.26 3.36.96.1-.75.4-1.26.73-1.55-2.55-.29-5.24-1.28-5.24-5.69 0-1.26.45-2.28 1.19-3.09-.12-.29-.52-1.46.11-3.05 0 0 .97-.31 3.17 1.18a11 11 0 0 1 5.77 0c2.2-1.49 3.16-1.18 3.16-1.18.64 1.59.24 2.76.12 3.05.74.81 1.18 1.83 1.18 3.09 0 4.42-2.69 5.39-5.26 5.68.42.36.78 1.06.78 2.14v3.17c0 .31.21.67.8.55A11.5 11.5 0 0 0 12 .5Z"
    />
  ),
  facebook: (
    <>
      <circle cx="12" cy="12" r="11.5" fill="#0866FF" />
      <path fill="#fff" d="M16.1 15.3l.5-3.3h-3.2V9.9c0-.9.45-1.8 1.87-1.8h1.45V5.3s-1.32-.22-2.57-.22c-2.62 0-4.34 1.58-4.34 4.46V12H6.9v3.3h2.91v8.02a11.7 11.7 0 0 0 3.59 0V15.3h2.7Z" />
    </>
  ),
};
