"use client";

import { useRouter } from "next/navigation";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/Button";
import { Field } from "@/components/Field";
import { Notice } from "@/components/Notice";
import { fieldErrors } from "@/lib/api";
import { signIn } from "./session";

/**
 * @param number whose PIN is probably next, when that is known
 * @param connecting whether an account from somewhere else should belong to this person afterwards
 */
export function LoginForm({ number, connecting = false }: { number?: string; connecting?: boolean }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const login = useMutation({
    mutationFn: signIn,
    onSuccess: (user) => {
      // Someone else may have used this browser before.
      queryClient.clear();
      queryClient.setQueryData(["me"], user);
      router.replace(connecting && user.shared ? "/account?problem=shared" : "/");
    },
  });
  const errors = fieldErrors(login.error);
  const hasFieldErrors = Object.keys(errors).length > 0;

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    login.mutate({ phone: String(form.get("phone")), pin: String(form.get("pin")) });
  }

  return (
    <form onSubmit={submit} className="grid gap-5">
      {login.error && !hasFieldErrors && <Notice>{login.error.message}</Notice>}
      <Field
        label="Mobile number"
        name="phone"
        type="tel"
        autoComplete="username"
        defaultValue={number}
        required
        error={errors.phone}
      />
      <Field
        label="PIN"
        name="pin"
        type="password"
        inputMode="numeric"
        autoComplete="current-password"
        maxLength={6}
        autoFocus={number !== undefined}
        required
        error={errors.pin}
      />
      <Button type="submit" disabled={login.isPending || login.isSuccess} className="min-h-14 text-lg">
        {login.isPending ? "Signing in…" : "Sign in"}
      </Button>
    </form>
  );
}
