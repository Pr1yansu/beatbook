import type { Metadata } from "next";
import Link from "next/link";
import { EntryPage } from "@/components/EntryPage";
import { Notice } from "@/components/Notice";
import { LoginForm } from "@/features/session/LoginForm";
import { SocialSignIn } from "@/features/session/SocialSignIn";
import { WaitingAccount } from "@/features/session/WaitingAccount";
import { socialProblem } from "@/features/session/providers";
import { hasReceipt } from "@/server/register";
import { readNumber } from "@/server/session";
import { readWaiting } from "@/server/social";

export const metadata: Metadata = { title: "Sign in" };

export default async function LoginPage({ searchParams }: PageProps<"/login">) {
  const [{ problem }, waiting, number, asked] = await Promise.all([
    searchParams,
    readWaiting(),
    readNumber(),
    hasReceipt(),
  ]);
  const message = socialProblem(typeof problem === "string" ? problem : undefined);
  return (
    <EntryPage
      title="Sign in"
      intro="Use the mobile number and PIN your admin gave you."
      beside={<p className="text-4xl leading-tight font-bold text-balance">Every shop and every lead in one place</p>}
    >
      {message && (
        <div className="mb-6">
          <Notice>{message}</Notice>
        </div>
      )}
      {waiting && <WaitingAccount provider={waiting.provider} label={waiting.label} />}
      <LoginForm number={waiting ? number : undefined} connecting={waiting !== null} />
      {!waiting && <SocialSignIn />}
      {!waiting && (
        <Link
          href="/demo"
          prefetch={false}
          className="mt-3 grid min-h-14 place-items-center rounded-full bg-mint px-6 text-lg font-semibold text-on-mint transition hover:brightness-95"
        >
          Try the demo
        </Link>
      )}
      <p className="mt-8 text-center text-muted">
        {asked ? "Your company is registered. " : "Is your company new here? "}
        <Link
          href={asked ? "/register/waiting" : "/register"}
          className="inline-block py-2 font-semibold text-primary underline-offset-4 hover:underline"
        >
          {asked ? "See if it is approved" : "Register it"}
        </Link>
      </p>
    </EntryPage>
  );
}
