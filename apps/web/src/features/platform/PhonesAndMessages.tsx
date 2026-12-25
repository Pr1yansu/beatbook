import { Tag, type TagLook } from "@/components/Tag";
import type { Health } from "./report";

/** Whether the parts nobody looks at are working: what phones send, clashes between people, and WhatsApp. */
export function PhonesAndMessages({ health }: { health: Health }) {
  return (
    <section className="rounded-[36px] bg-white p-7">
      <h2 className="mb-5 text-xl font-semibold">Phones and messages</h2>
      <ul className="grid gap-x-10 gap-y-5 md:grid-cols-3">
        <Line
          value={health.operations}
          name={`changes sent by ${health.phones} ${health.phones === 1 ? "phone" : "phones"}`}
          wrong={health.refused}
          says="refused"
          look="peach"
        />
        <Line value={health.conflicts} name="clashes between a rep and the office" wrong={health.conflictsOpen} says="waiting" look="butter" />
        <Line value={health.messages} name="WhatsApp messages sent" wrong={health.messagesFailed} says="failed" look="peach" />
      </ul>
    </section>
  );
}

type LineProps = { value: number; name: string; wrong: number; says: string; look: TagLook };

function Line({ value, name, wrong, says, look }: LineProps) {
  return (
    <li>
      <span className="block text-2xl font-bold">{value.toLocaleString("en-IN")}</span>
      <span className="mt-0.5 mb-3 block text-muted">{name}</span>
      <Tag look={wrong > 0 ? look : "mint"}>{wrong > 0 ? `${wrong} ${says}` : `None ${says}`}</Tag>
    </li>
  );
}
