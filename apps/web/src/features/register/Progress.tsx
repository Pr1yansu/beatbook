"use client";

import Link from "next/link";
import { EntryPage } from "@/components/EntryPage";
import { QueryStatus } from "@/components/QueryStatus";
import { LoginForm } from "@/features/session/LoginForm";
import { SocialSignIn } from "@/features/session/SocialSignIn";
import { Steps } from "./Steps";
import { useProgress } from "./register";

const link =
  "grid min-h-14 place-items-center rounded-full bg-primary px-6 text-lg font-semibold text-white transition-colors hover:bg-primary-dark";

/** What has become of a registration. It turns into the sign-in page as soon as somebody says yes. */
export function Progress({ number }: { number?: string }) {
  const progress = useProgress();
  const request = progress.data;

  if (request === undefined) {
    return (
      <EntryPage title="Your registration" intro="Looking it up." beside={<Steps current={1} />}>
        <QueryStatus query={progress} />
      </EntryPage>
    );
  }
  if (request === null) {
    return (
      <EntryPage title="Nothing is waiting" intro="Nobody registered a company in this browser." beside={<Steps current={1} />}>
        <Link href="/register" className={link}>
          Register your company
        </Link>
      </EntryPage>
    );
  }
  if (request.status === "APPROVED") {
    return (
      <EntryPage title={`${request.company} is approved`} intro="Sign in with the PIN you chose." beside={<Steps current={3} />}>
        <LoginForm number={number} />
        {request.provider && <SocialSignIn />}
      </EntryPage>
    );
  }
  if (request.status === "DECLINED") {
    return (
      <EntryPage
        title={`${request.company} was not approved`}
        intro="If something in the form was wrong, you can register again."
        beside={<Steps current={1} />}
      >
        <Link href="/register" className={link}>
          Register again
        </Link>
      </EntryPage>
    );
  }
  return (
    <EntryPage
      title={`${request.company} is waiting for approval`}
      intro="The owner of Beatbook has to say yes before you can sign in."
      beside={<Steps current={2} />}
    >
      <div role="status" className="flex items-center gap-5 rounded-3xl bg-butter px-6 py-5 text-on-butter">
        <span aria-hidden className="relative grid size-4 shrink-0 place-items-center">
          <span className="absolute size-4 rounded-full bg-on-butter/40 motion-safe:animate-ping" />
          <span className="size-3 rounded-full bg-on-butter" />
        </span>
        <span>
          <span className="block font-semibold">This page changes when they decide.</span>
          You can also close it and come back later.
        </span>
      </div>
      <p className="mt-8 text-center text-muted">
        <Link href="/login" className="inline-block py-2 font-semibold text-primary underline-offset-4 hover:underline">
          Back to sign in
        </Link>
      </p>
    </EntryPage>
  );
}
