"use client";

import { useRouter } from "next/navigation";
import { Button } from "@/components/Button";
import { Field } from "@/components/Field";
import { Notice } from "@/components/Notice";
import { fieldErrors } from "@/lib/api";
import { goTo } from "@/lib/goTo";
import { useRegister } from "./register";

export function RegisterForm() {
  const router = useRouter();
  const register = useRegister();
  const errors = fieldErrors(register.error);
  const hasFieldErrors = Object.keys(errors).length > 0;

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    register.mutate(
      {
        company: String(form.get("company")),
        name: String(form.get("name")),
        phone: String(form.get("phone")),
        pin: String(form.get("pin")),
      },
      {
        onSuccess: ({ open }) => goTo(open ? "/" : "/register/waiting"),
        // The account from Google may have waited too long. What they typed stays.
        onError: () => router.refresh(),
      },
    );
  }

  return (
    <form onSubmit={submit} className="grid gap-5">
      {register.error && !hasFieldErrors && <Notice>{register.error.message}</Notice>}
      <Field label="Company" name="company" autoComplete="organization" maxLength={100} required error={errors.company} />
      <Field label="Your name" name="name" autoComplete="name" maxLength={100} required error={errors.name} />
      <div className="grid gap-5 sm:grid-cols-2">
        <Field label="Mobile number" name="phone" type="tel" autoComplete="username" required error={errors.phone} />
        <Field
          label="Choose a PIN"
          name="pin"
          type="password"
          inputMode="numeric"
          autoComplete="new-password"
          placeholder="4 to 6 digits"
          maxLength={6}
          required
          error={errors.pin}
        />
      </div>
      <Button type="submit" disabled={register.isPending || register.isSuccess} className="min-h-14 text-lg">
        {register.isPending || register.isSuccess ? "Registering…" : "Register"}
      </Button>
    </form>
  );
}
