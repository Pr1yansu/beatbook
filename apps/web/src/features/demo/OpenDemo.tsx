"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useMutation } from "@tanstack/react-query";
import { Button } from "@/components/Button";
import { EntryPage } from "@/components/EntryPage";
import { Notice } from "@/components/Notice";
import { goTo } from "@/lib/goTo";
import { openDemo } from "./demo";

/** After this long somebody deserves to know why nothing happens. */
const EXPLAIN_AFTER = 4000;

const beside = <p className="text-4xl leading-tight font-bold text-balance">Look around as long as you like</p>;

/** @param signedIn somebody who is signed in would lose their place, so they are asked first */
export function OpenDemo({ signedIn }: { signedIn: boolean }) {
  const [agreed, setAgreed] = useState(!signedIn);

  if (agreed) return <Opening />;
  return (
    <EntryPage title="Open the demo?" intro="You are signed in already. The demo opens in place of that." beside={beside}>
      <div className="flex flex-wrap gap-3">
        <Button onClick={() => setAgreed(true)}>Open the demo</Button>
        <Link
          href="/"
          className="grid min-h-12 place-items-center rounded-full bg-quiet px-6 font-semibold text-primary transition-colors hover:bg-sky"
        >
          Stay where I am
        </Link>
      </div>
    </EntryPage>
  );
}

function Opening() {
  const { mutate, error } = useMutation({ mutationFn: openDemo, onSuccess: () => goTo("/") });
  const [slow, setSlow] = useState(false);

  useEffect(() => {
    mutate("ADMIN");
    const timer = setTimeout(() => setSlow(true), EXPLAIN_AFTER);
    return () => clearTimeout(timer);
  }, [mutate]);

  if (error) {
    return (
      <EntryPage title="The demo did not open" intro="That was not your fault." beside={beside}>
        <Notice action={{ label: "Try again", onClick: () => mutate("ADMIN") }}>{error.message}</Notice>
      </EntryPage>
    );
  }
  return (
    <EntryPage title="Opening the demo" intro="You need no number and no PIN." beside={beside}>
      <div role="status" className="flex items-center gap-5 rounded-3xl bg-butter px-6 py-5 text-on-butter">
        <span aria-hidden className="relative grid size-4 shrink-0 place-items-center">
          <span className="absolute size-4 rounded-full bg-on-butter/40 motion-safe:animate-ping" />
          <span className="size-3 rounded-full bg-on-butter" />
        </span>
        {slow ? "The server was asleep. It needs about a minute to wake up." : "One moment."}
      </div>
    </EntryPage>
  );
}
