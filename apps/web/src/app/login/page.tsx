import type { Metadata } from "next";
import Image from "next/image";
import { Logo } from "@/components/Logo";
import { LoginForm } from "@/features/session/LoginForm";
import { SocialSignIn } from "@/features/session/SocialSignIn";
import { WaitingAccount } from "@/features/session/WaitingAccount";
import { socialProblem } from "@/features/session/providers";
import { Notice } from "@/components/Notice";
import { readNumber } from "@/server/session";
import { readWaiting } from "@/server/social";

export const metadata: Metadata = { title: "Sign in" };

export default async function LoginPage({ searchParams }: PageProps<"/login">) {
  const [{ problem }, waiting, number] = await Promise.all([searchParams, readWaiting(), readNumber()]);
  const message = socialProblem(typeof problem === "string" ? problem : undefined);
  return (
    <main className="mx-auto grid min-h-dvh max-w-6xl content-center gap-4 p-4 lg:grid-cols-2">
      <section className="hidden flex-col justify-between rounded-[44px] bg-sky p-10 text-on-sky lg:flex">
        <p className="text-4xl leading-tight font-bold text-balance">Every shop and every lead in one place</p>
        <Image src="/art/city.png" alt="" width={1000} height={418} priority className="h-auto w-full" />
      </section>
      <section className="rounded-[44px] bg-white p-7 sm:p-12">
        <Logo />
        <h1 className="mt-12 text-3xl font-bold">Sign in</h1>
        <p className="mt-2 mb-8 text-muted">Use the mobile number and PIN your admin gave you.</p>
        {message && (
          <div className="mb-6">
            <Notice>{message}</Notice>
          </div>
        )}
        {waiting && <WaitingAccount provider={waiting.provider} label={waiting.label} />}
        <LoginForm number={waiting ? number : undefined} />
        {!waiting && <SocialSignIn />}
      </section>
    </main>
  );
}
