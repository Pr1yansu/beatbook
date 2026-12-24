import { useId, useState } from "react";
import { Button } from "@/components/Button";
import { Field, inputLook } from "@/components/Field";
import { Notice } from "@/components/Notice";
import type { User } from "@/features/session/session";
import { fieldErrors } from "@/lib/api";
import { useReps, useSaveLead, type Lead } from "./leads";

type Props = { lead?: Lead; user: User; onSaved: () => void };

export function LeadForm({ lead, user, onSaved }: Props) {
  // The board reloads behind this form. Keeping the lead as it was opened means a save
  // is still checked against the version the person actually read.
  const [original] = useState(lead);
  const save = useSaveLead(original);
  const errors = fieldErrors(save.error);

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const text = (name: string) => String(form.get(name) ?? "").trim() || null;

    save.mutate(
      {
        name: text("name") ?? "",
        phone: text("phone"),
        valueRupees: Number(form.get("value")),
        note: text("note"),
        ownerId: text("owner"),
      },
      { onSuccess: onSaved },
    );
  }

  return (
    <form onSubmit={submit} className="grid gap-4">
      <Field label="Shop name" name="name" defaultValue={original?.name} maxLength={200} required error={errors.name} />
      <Field label="Phone (optional)" name="phone" type="tel" defaultValue={original?.phone ?? ""} error={errors.phone} />
      <Field
        label="Expected value in rupees"
        name="value"
        type="number"
        min={0}
        step={1}
        defaultValue={original?.valueRupees}
        required
        error={errors.valueRupees}
      />
      {user.role !== "REP" && <OwnerSelect owner={original && { id: original.ownerId, name: original.ownerName }} />}
      <Field label="Note (optional)" name="note" defaultValue={original?.note ?? ""} maxLength={1000} error={errors.note} />
      {save.error && Object.keys(errors).length === 0 && <Notice>{save.error.message}</Notice>}
      <Button type="submit" disabled={save.isPending} className="mt-2">
        {save.isPending ? "Saving…" : "Save lead"}
      </Button>
    </form>
  );
}

function OwnerSelect({ owner }: { owner?: { id: string; name: string } }) {
  const id = useId();
  const reps = useReps(true);

  if (!reps.data) {
    return reps.error ? <Notice>{reps.error.message}</Notice> : <p className="text-muted">Loading reps…</p>;
  }
  // Someone who has left is not in the list, but may still own this lead.
  const missingOwner = owner && !reps.data.some((rep) => rep.id === owner.id) ? owner : undefined;

  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block font-medium">
        Rep
      </label>
      <select id={id} name="owner" required defaultValue={owner?.id ?? ""} className={inputLook}>
        <option value="" disabled>
          Choose a rep
        </option>
        {missingOwner && <option value={missingOwner.id}>{missingOwner.name} (inactive)</option>}
        {reps.data.map((rep) => (
          <option key={rep.id} value={rep.id}>
            {rep.area ? `${rep.name}, ${rep.area}` : rep.name}
          </option>
        ))}
      </select>
    </div>
  );
}
