import { useState } from "react";
import { Button } from "@/components/Button";
import { Field } from "@/components/Field";
import { Notice } from "@/components/Notice";
import { fieldErrors, isConflict } from "@/lib/api";
import { useSaveCustomer, type Customer } from "./customers";

type Props = {
  customer?: Customer;
  onSaved: (customer: Customer) => void;
  /** Called when someone else saved first and this person wants to see their version. */
  onReload?: () => void;
};

export function CustomerForm({ customer, onSaved, onReload }: Props) {
  // Saves are checked against the version that was on screen, even if the page reloads it meanwhile.
  const [original] = useState(customer);
  const save = useSaveCustomer(original);
  const errors = fieldErrors(save.error);

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const text = (name: string) => String(form.get(name) ?? "").trim() || null;

    save.mutate(
      {
        name: text("name") ?? "",
        ownerName: text("ownerName"),
        phone: text("phone"),
        address: text("address"),
        area: text("area"),
      },
      { onSuccess: onSaved },
    );
  }

  return (
    <form onSubmit={submit} className="grid gap-4">
      <Field label="Shop name" name="name" defaultValue={original?.name} maxLength={200} required error={errors.name} />
      <Field
        label="Owner's name"
        name="ownerName"
        defaultValue={original?.ownerName ?? ""}
        maxLength={100}
        error={errors.ownerName}
      />
      <Field label="Phone" name="phone" type="tel" defaultValue={original?.phone ?? ""} error={errors.phone} />
      <Field label="Address" name="address" defaultValue={original?.address ?? ""} maxLength={300} error={errors.address} />
      <Field label="Area" name="area" defaultValue={original?.area ?? ""} maxLength={100} error={errors.area} />
      {save.error && Object.keys(errors).length === 0 && (
        <Notice
          action={isConflict(save.error) && onReload ? { label: "Show the latest", onClick: onReload } : undefined}
        >
          {save.error.message}
        </Notice>
      )}
      <Button type="submit" disabled={save.isPending} className="mt-2">
        {save.isPending ? "Saving…" : "Save customer"}
      </Button>
    </form>
  );
}
