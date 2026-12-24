"use client";

import { useEffect, useRef } from "react";
import { Icon } from "./Icon";

type Props = { title: string; onClose: () => void; children: React.ReactNode };

/** Uses the browser's own dialog, which traps focus and closes on Escape. Shown for as long as it is rendered. */
export function Dialog({ title, onClose, children }: Props) {
  const ref = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const dialog = ref.current;
    dialog?.showModal();
    return () => dialog?.close();
  }, []);

  return (
    <dialog
      ref={ref}
      aria-label={title}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      className="m-auto w-[min(32rem,calc(100vw-2rem))] rounded-[36px] bg-white p-6 text-ink backdrop:bg-ink/40 sm:p-8"
    >
      <div className="mb-5 flex items-start justify-between gap-4">
        <h2 className="text-2xl font-bold break-words">{title}</h2>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close"
          className="-mt-1 -mr-1 grid size-11 shrink-0 place-items-center rounded-full hover:bg-surface"
        >
          <Icon name="close" />
        </button>
      </div>
      {children}
    </dialog>
  );
}
