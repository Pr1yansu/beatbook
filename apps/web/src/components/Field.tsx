import { useId } from "react";

type Props = React.ComponentProps<"input"> & { label: string; error?: string };

export const inputLook =
  "w-full rounded-2xl border-2 border-transparent bg-surface px-4 py-3 focus:border-primary focus:outline-none aria-invalid:border-danger";

export function Field({ label, error, ...props }: Props) {
  const id = useId();
  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block font-medium">
        {label}
      </label>
      <input
        id={id}
        className={inputLook}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        {...props}
      />
      {error && (
        <p id={`${id}-error`} className="mt-1.5 text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
