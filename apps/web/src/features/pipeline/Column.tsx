import Image from "next/image";
import { useDroppable } from "@dnd-kit/core";
import { rupees } from "@/lib/format";
import { DraggableLeadCard } from "./LeadCard";
import { stageNames, type Lead, type Stage } from "./leads";

const looks: Partial<Record<Stage, { colours: string; art: string }>> = {
  NEW: { colours: "bg-sky text-on-sky", art: "/art/shops.png" },
  CONTACTED: { colours: "bg-violet text-on-violet", art: "/art/bubbles.png" },
  QUOTED: { colours: "bg-butter text-on-butter", art: "/art/quote.png" },
  WON: { colours: "bg-mint text-on-mint", art: "/art/trophy.png" },
};

type Props = {
  stage: Stage;
  leads: Lead[];
  canDrag: boolean;
  refusesDrop: boolean;
  onOpen: (lead: Lead) => void;
};

export function Column({ stage, leads, canDrag, refusesDrop, onOpen }: Props) {
  const { setNodeRef, isOver } = useDroppable({ id: stage, disabled: refusesDrop });
  const look = looks[stage];
  const total = leads.reduce((sum, lead) => sum + lead.valueRupees, 0);

  return (
    <section
      ref={setNodeRef}
      aria-label={stageNames[stage]}
      className={`flex min-h-[70dvh] lg:min-h-[calc(100dvh-10rem)] w-72 shrink-0 flex-col rounded-[36px] p-2.5 transition-[opacity,box-shadow] lg:w-auto lg:min-w-56 lg:flex-1 ${look?.colours} ${
        refusesDrop ? "opacity-40" : ""
      } ${isOver ? "ring-4 ring-primary" : ""}`}
    >
      <header className="flex items-baseline justify-between gap-2 px-3.5 pt-3 pb-4">
        <h2 className="text-xl font-bold">{stageNames[stage]}</h2>
        <p className="font-semibold">{rupees(total)}</p>
      </header>
      {leads.length === 0 ? (
        <p className="px-3.5">{stage === "WON" ? "Nothing won in the last 30 days." : "No leads here."}</p>
      ) : (
        <ul className="grid gap-2">
          {leads.map((lead) => (
            <li key={lead.id}>
              <DraggableLeadCard lead={lead} disabled={!canDrag} onOpen={() => onOpen(lead)} />
            </li>
          ))}
        </ul>
      )}
      {look && <Image src={look.art} alt="" width={212} height={153} className="mx-auto mt-auto h-32 w-auto pt-4" />}
    </section>
  );
}
