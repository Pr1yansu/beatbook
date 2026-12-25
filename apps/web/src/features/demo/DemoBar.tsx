"use client";

import { useMutation } from "@tanstack/react-query";
import { roleNames, signOut, type User } from "@/features/session/session";
import { goTo } from "@/lib/goTo";
import { demoRoles, openDemo } from "./demo";

/** Above every page of the demo: who the visitor is right now, and how to become somebody else. */
export function DemoBar({ user }: { user: User }) {
  const change = useMutation({ mutationFn: openDemo, onSuccess: () => goTo("/") });

  async function register() {
    await signOut().catch(() => {});
    goTo("/register");
  }

  return (
    <section
      aria-label="Demo"
      className="mb-6 flex flex-wrap items-center gap-x-5 gap-y-2 rounded-[28px] bg-white py-2 pr-2 pl-6"
    >
      <p className="py-2 font-semibold">{change.error?.message ?? "This is a demo. See it as"}</p>
      <div className="flex gap-1.5">
        {demoRoles.map((role) => (
          <button
            key={role}
            type="button"
            aria-pressed={role === user.role}
            disabled={change.isPending}
            onClick={() => role !== user.role && change.mutate(role)}
            className={`min-h-11 rounded-full px-4 font-semibold transition-colors ${
              role === user.role ? "bg-selected text-on-sky" : "text-muted hover:bg-quiet"
            }`}
          >
            {roleNames[role]}
          </button>
        ))}
      </div>
      <button
        type="button"
        onClick={register}
        className="min-h-11 rounded-full bg-primary px-5 font-semibold text-white transition-colors hover:bg-primary-dark sm:ml-auto"
      >
        Register your company
      </button>
    </section>
  );
}
