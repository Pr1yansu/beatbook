import { useId } from "react";
import { Button } from "@/components/Button";
import { Field, inputLook } from "@/components/Field";
import { Notice } from "@/components/Notice";
import { roleNames, type Role } from "@/features/session/session";
import { fieldErrors } from "@/lib/api";
import { useAddPerson } from "./people";

export function PersonForm({ onSaved }: { onSaved: () => void }) {
  const add = useAddPerson();
  const errors = fieldErrors(add.error);
  const roleId = useId();

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    add.mutate(
      {
        name: String(form.get("name")),
        phone: String(form.get("phone")),
        role: form.get("role") as Role,
        area: String(form.get("area")).trim() || null,
        pin: String(form.get("pin")),
      },
      { onSuccess: onSaved },
    );
  }

  return (
    <form onSubmit={submit} className="grid gap-4" autoComplete="off">
      <Field label="Name" name="name" maxLength={100} required error={errors.name} />
      <Field label="Mobile number" name="phone" type="tel" required error={errors.phone} />
      <div>
        <label htmlFor={roleId} className="mb-1.5 block font-medium">
          Role
        </label>
        <select id={roleId} name="role" defaultValue="REP" className={inputLook}>
          {Object.entries(roleNames).map(([role, name]) => (
            <option key={role} value={role}>
              {name}
            </option>
          ))}
        </select>
      </div>
      <Field label="Area" name="area" maxLength={100} error={errors.area} />
      <Field label="First PIN, 4 to 6 digits" name="pin" inputMode="numeric" maxLength={6} required error={errors.pin} />
      {add.error && Object.keys(errors).length === 0 && <Notice>{add.error.message}</Notice>}
      <Button type="submit" disabled={add.isPending} className="mt-2">
        {add.isPending ? "Saving…" : "Add person"}
      </Button>
    </form>
  );
}
