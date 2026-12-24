import { useDraggable } from "@dnd-kit/core";
import { Avatar } from "@/components/Avatar";
import { daysSince, relativeDay, rupees, shortDate } from "@/lib/format";
import type { Lead } from "./leads";

const QUOTE_IS_LATE_AFTER_DAYS = 3;

type Props = { lead: Lead; lifted?: boolean; onOpen?: () => void };

export function LeadCard({ lead, lifted = false, onOpen }: Props) {
  const age = ageOf(lead);
  return (
    <article
      className={`relative rounded-[28px] bg-white p-5 text-ink transition-shadow hover:shadow-md ${
        lifted ? "rotate-2 cursor-grabbing shadow-xl" : ""
      }`}
    >
      <h3 className="font-semibold break-words">
        {/* The button's ::after covers the whole card, so clicking anywhere opens it. */}
        <button type="button" onClick={onOpen} className="text-left after:absolute after:inset-0 after:rounded-[28px]">
          {lead.name}
        </button>
      </h3>
      <p className="mt-1 text-2xl font-bold">{rupees(lead.valueRupees)}</p>
      <div className="mt-3 flex items-center gap-2 text-sm">
        <Avatar name={lead.ownerName} small />
        <span className="min-w-0 flex-1 truncate font-medium text-muted">{lead.ownerName.split(" ")[0]}</span>
        <span className={age.late ? "font-semibold text-danger" : "text-muted"}>{age.text}</span>
      </div>
    </article>
  );
}

export function DraggableLeadCard({ lead, disabled, onOpen }: { lead: Lead; disabled: boolean; onOpen: () => void }) {
  const { setNodeRef, listeners, isDragging } = useDraggable({
    id: lead.id,
    disabled: disabled || lead.saving || lead.nextStages.length === 0,
  });

  // Keyboard users move leads with the buttons inside the opened lead, so only pointers drag.
  return (
    <div ref={setNodeRef} {...listeners} className={isDragging ? "opacity-30" : lead.saving ? "opacity-70" : ""}>
      <LeadCard lead={lead} onOpen={onOpen} />
    </div>
  );
}

function ageOf(lead: Lead) {
  if (lead.stage === "WON") {
    return { text: shortDate(lead.stageChangedAt), late: false };
  }
  const days = daysSince(lead.stageChangedAt);
  if (lead.stage === "QUOTED" && days >= QUOTE_IS_LATE_AFTER_DAYS) {
    return { text: `Waiting ${days} days`, late: true };
  }
  return { text: relativeDay(lead.stageChangedAt), late: false };
}
