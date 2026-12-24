import { Avatar } from "@/components/Avatar";
import { Tag } from "@/components/Tag";
import { daysSince, paise, shortDate, time } from "@/lib/format";
import type { RepToday } from "./reports";

const QUIET_AFTER_MINUTES = 30;

/** "now" is the moment the numbers were loaded. */
export function RepTable({ reps, now }: { reps: RepToday[]; now: number }) {
  return (
    <section className="rounded-[36px] bg-white p-4">
      <h2 className="px-3 pt-3 pb-4 text-xl font-semibold">Your reps</h2>
      <ul className="grid gap-1">
        {reps.map((rep) => (
          <li
            key={rep.id}
            className="grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-2 rounded-2xl bg-row px-4 py-3 md:grid-cols-[auto_minmax(0,1.2fr)_minmax(0,1fr)_7rem_10.5rem]"
          >
            <Avatar name={rep.name} />
            <span className="min-w-0">
              <span className="block truncate font-semibold">{rep.name}</span>
              <span className="text-sm text-muted">{rep.area}</span>
            </span>
            <span className="order-last col-span-3 flex items-center gap-3 text-sm text-muted md:order-none md:col-span-1">
              <span aria-hidden className="h-2 flex-1 overflow-hidden rounded-full bg-quiet">
                <span
                  className="block h-full rounded-full bg-primary"
                  style={{ width: `${rep.planned ? (rep.done / rep.planned) * 100 : 0}%` }}
                />
              </span>
              {rep.planned ? `${rep.done} of ${rep.planned}` : "No route"}
            </span>
            <span className="text-right font-bold">{paise(rep.orderedPaise)}</span>
            <span className="col-span-3 text-right md:col-span-1">
              <LastSync at={rep.syncedAt} now={now} />
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}

function LastSync({ at, now }: { at: string | null; now: number }) {
  if (!at) return <Tag look="quiet">Never synced</Tag>;
  if (daysSince(at) > 0) return <Tag look="quiet">Synced {shortDate(at)}</Tag>;
  const minutes = Math.floor((now - Date.parse(at)) / 60_000);
  return minutes < QUIET_AFTER_MINUTES ? (
    <Tag look="mint">Synced {time(at)}</Tag>
  ) : (
    <Tag look="butter">Quiet since {time(at)}</Tag>
  );
}
