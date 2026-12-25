import { Button } from "@/components/Button";
import { Field } from "@/components/Field";
import { Notice } from "@/components/Notice";
import { fieldErrors } from "@/lib/api";
import { useRenameCompany } from "./workspaces";

export function RenameCompany({ name, onSaved }: { name: string; onSaved: () => void }) {
  const rename = useRenameCompany();
  const errors = fieldErrors(rename.error);

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    rename.mutate(String(new FormData(event.currentTarget).get("name")), { onSuccess: onSaved });
  }

  return (
    <form onSubmit={submit} className="grid gap-4" autoComplete="off">
      <Field label="Company" name="name" defaultValue={name} maxLength={100} required error={errors.name} />
      {rename.error && Object.keys(errors).length === 0 && <Notice>{rename.error.message}</Notice>}
      <Button type="submit" disabled={rename.isPending} className="mt-2">
        {rename.isPending ? "Saving…" : "Save"}
      </Button>
    </form>
  );
}
