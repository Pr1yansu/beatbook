"use client";

import Image from "next/image";
import { Button } from "@/components/Button";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { settlesConflicts, useMe } from "@/features/session/session";
import { dateAndTime } from "@/lib/format";
import { fieldName, shownValue, useConflicts, useSettleConflict, type Conflict } from "./conflicts";

export function ConflictList() {
  const { data: user } = useMe();
  return user && settlesConflicts(user) ? <Conflicts /> : <Notice>Only managers settle conflicts.</Notice>;
}

function Conflicts() {
  const conflicts = useConflicts();
  const settle = useSettleConflict();

  return (
    <div className="grid gap-5">
      <PageTitle title="Conflicts">
        A rep without signal and the office changed the same thing. Choose which one to keep.
      </PageTitle>
      {settle.error && <Notice action={{ label: "Dismiss", onClick: settle.reset }}>{settle.error.message}</Notice>}
      <QueryStatus query={conflicts} />
      {conflicts.data?.length === 0 && (
        <section className="flex flex-wrap items-center justify-between gap-6 rounded-[44px] bg-mint p-8 text-on-mint sm:px-11">
          <div>
            <h2 className="text-3xl font-bold">No conflicts left</h2>
            <p className="mt-2">Reps get your choices on their next sync.</p>
          </div>
          <Image src="/art/cloudok.png" alt="" width={220} height={169} className="h-auto w-44" />
        </section>
      )}
      {conflicts.data?.map((conflict) => (
        <ConflictCard
          key={conflict.id}
          conflict={conflict}
          disabled={settle.isPending}
          onKeep={(keep) => settle.mutate({ conflict, keep })}
        />
      ))}
    </div>
  );
}

type CardProps = { conflict: Conflict; disabled: boolean; onKeep: (side: "REP" | "OFFICE") => void };

function ConflictCard({ conflict, disabled, onKeep }: CardProps) {
  const rep = conflict.repName.split(" ")[0];
  const repValue = shownValue(conflict, conflict.repValue);
  const officeValue = shownValue(conflict, conflict.officeValue);
  return (
    <article aria-label={`${conflict.recordName}, ${fieldName(conflict)}`} className="rounded-[44px] bg-white p-4">
      <h2 className="px-4 pt-3 pb-5 text-2xl font-semibold">
        Which {fieldName(conflict)} is right for {conflict.recordName}?
      </h2>
      <div className="grid gap-3 md:grid-cols-2">
        <section className="grid content-between gap-7 rounded-[36px] bg-sky p-7 text-on-sky">
          <div>
            <h3 className="font-semibold">From {rep}&apos;s phone</h3>
            <p className="mt-3 text-3xl font-bold break-words">{repValue}</p>
            <p className="mt-2">Arrived {dateAndTime(conflict.createdAt)}</p>
          </div>
          <Button disabled={disabled} onClick={() => onKeep("REP")}>
            Keep {rep}&apos;s version
          </Button>
        </section>
        <section className="grid content-between gap-7 rounded-[36px] bg-row p-7">
          <div>
            <h3 className="font-semibold">From the office</h3>
            <p className="mt-3 text-3xl font-bold break-words">{officeValue}</p>
            <p className="mt-2 text-muted">In use until you choose</p>
          </div>
          <Button look="quiet" disabled={disabled} onClick={() => onKeep("OFFICE")}>
            Keep the office version
          </Button>
        </section>
      </div>
    </article>
  );
}
