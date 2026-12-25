import type { Metadata } from "next";
import Link from "next/link";
import { EntryPage } from "@/components/EntryPage";
import { Notice } from "@/components/Notice";
import { RegisterForm } from "@/features/register/RegisterForm";
import { Steps } from "@/features/register/Steps";
import { SocialRegister } from "@/features/session/SocialSignIn";
import { WaitingAccount } from "@/features/session/WaitingAccount";
import { socialProblem } from "@/features/session/providers";
import { readWaiting } from "@/server/social";

export const metadata: Metadata = { title: "Register your company" };

export default async function RegisterPage({ searchParams }: PageProps<"/register">) {
  const [{ problem }, waiting] = await Promise.all([searchParams, readWaiting()]);
  const message = socialProblem(typeof problem === "string" ? problem : undefined);
  return (
    <EntryPage
      title="Register your company"
      intro="You become its first admin, and add your team once it is approved."
      beside={<Steps current={1} />}
    >
      {message && (
        <div className="mb-6">
          <Notice>{message}</Notice>
        </div>
      )}
      {waiting && <WaitingAccount provider={waiting.provider} label={waiting.label} registering />}
      {!waiting && <SocialRegister />}
      <RegisterForm />
      <p className="mt-8 text-center text-muted">
        Do you have a PIN already?{" "}
        <Link href="/login" className="inline-block py-2 font-semibold text-primary underline-offset-4 hover:underline">
          Sign in
        </Link>
      </p>
    </EntryPage>
  );
}
