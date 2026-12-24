import { useState } from "react";
import { Button } from "@/components/Button";
import { Dialog } from "@/components/Dialog";
import { canChangeLeads, type User } from "@/features/session/session";
import { dateAndTime, phoneNumber, rupees } from "@/lib/format";
import { LeadForm } from "./LeadForm";
import { stageNames, useHistory, type Lead, type Stage } from "./leads";

type Props = { lead: Lead; user: User; onMove: (to: Stage) => void; onClose: () => void };

export function LeadDialog({ lead, user, onMove, onClose }: Props) {
  const [editing, setEditing] = useState(false);

  if (editing) {
    return (
      <Dialog title={`Edit ${lead.name}`} onClose={onClose}>
        <LeadForm lead={lead} user={user} onSaved={() => setEditing(false)} />
      </Dialog>
    );
  }

  return (
    <Dialog title={lead.name} onClose={onClose}>
      <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-2">
        <Detail label="Value">{rupees(lead.valueRupees)}</Detail>
        <Detail label="Rep">{lead.ownerName}</Detail>
        {lead.phone && (
          <Detail label="Phone">
            <a href={`tel:+91${lead.phone}`} className="text-primary underline underline-offset-4">
              {phoneNumber(lead.phone)}
            </a>
          </Detail>
        )}
        {lead.note && <Detail label="Note">{lead.note}</Detail>}
      </dl>

      {canChangeLeads(user) && (
        <>
          {lead.nextStages.length > 0 && <h3 className="mt-7 mb-3 font-semibold">Move to</h3>}
          <div className="flex flex-wrap gap-2">
            {lead.nextStages.map((stage) => (
              <Button key={stage} look={stage === "LOST" ? "danger" : "quiet"} onClick={() => onMove(stage)}>
                {stageNames[stage]}
              </Button>
            ))}
          </div>
        </>
      )}

      <History lead={lead} />

      {canChangeLeads(user) && (
        <Button className="mt-7 w-full" onClick={() => setEditing(true)}>
          Edit lead
        </Button>
      )}
    </Dialog>
  );
}

function Detail({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <>
      <dt className="text-muted">{label}</dt>
      <dd className="min-w-0 font-medium break-words">{children}</dd>
    </>
  );
}

function History({ lead }: { lead: Lead }) {
  const history = useHistory(lead);
  return (
    <>
      <h3 className="mt-7 mb-3 font-semibold">History</h3>
      {history.isPending && <p className="text-muted">Loading…</p>}
      {history.error && <p className="text-danger">{history.error.message}</p>}
      <ol className="grid gap-2">
        {history.data?.map((entry) => (
          <li key={entry.at + entry.to} className="flex flex-wrap justify-between gap-x-4 rounded-2xl bg-row px-4 py-3">
            <span>
              {entry.from ? `Moved to ${stageNames[entry.to]}` : "Added"} by {entry.by}
            </span>
            <time dateTime={entry.at} className="text-sm text-muted">
              {dateAndTime(entry.at)}
            </time>
          </li>
        ))}
      </ol>
    </>
  );
}
