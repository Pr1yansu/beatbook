import { Avatar } from "@/components/Avatar";
import { Tag } from "@/components/Tag";
import { monthAndYear, phoneNumber, relativeDay } from "@/lib/format";
import type { Workspace } from "./workspaces";

type Props = { workspace: Workspace; busy: boolean; onPause: () => void; onReopen: () => void };

export function WorkspaceRow({ workspace, busy, onPause, onReopen }: Props) {
  const { name, since, admin, adminPhone, people, shops, lastSeen, pausedAt, demo, own } = workspace;
  return (
    <li className="grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-2 rounded-2xl bg-row px-4 py-4 lg:grid-cols-[auto_minmax(0,1.5fr)_minmax(0,1.2fr)_minmax(0,1.1fr)_7rem_7rem]">
      <Avatar name={name} />
      <div className="min-w-0">
        <h2 className="font-semibold wrap-anywhere">{name}</h2>
        <p className="text-sm text-muted">Since {monthAndYear(since)}</p>
      </div>
      <div className="justify-self-end lg:col-start-5 lg:justify-self-start">
        <Status workspace={workspace} />
      </div>
      <div className="col-start-2 min-w-0 lg:col-start-3 lg:row-start-1">
        {admin && adminPhone ? (
          <>
            <p className="truncate">{admin}</p>
            <a href={`tel:+91${adminPhone}`} className="text-sm text-muted underline-offset-4 hover:underline">
              {phoneNumber(adminPhone)}
            </a>
          </>
        ) : (
          <p className="text-muted">Nobody is an admin</p>
        )}
      </div>
      <div className="col-start-2 lg:col-start-4 lg:row-start-1">
        <p>
          {plural(people, "person", "people")}, {plural(shops, "shop", "shops")}
        </p>
        <p className="text-sm text-muted">{lastSeen ? `Last active ${relativeDay(lastSeen).toLowerCase()}` : "Not started yet"}</p>
      </div>
      {!demo && !own && (
        <button
          type="button"
          disabled={busy}
          onClick={pausedAt ? onReopen : onPause}
          className="col-start-3 row-start-2 min-h-11 text-right font-semibold text-primary disabled:opacity-60 lg:col-start-6 lg:row-start-1"
        >
          {pausedAt ? "Open again" : "Pause"}
          <span className="sr-only"> {name}</span>
        </button>
      )}
    </li>
  );
}

function Status({ workspace }: { workspace: Workspace }) {
  if (workspace.demo) return <Tag look="sky">Demo</Tag>;
  if (workspace.own) return <Tag look="violet">Yours</Tag>;
  return workspace.pausedAt ? <Tag look="peach">Paused</Tag> : <Tag look="mint">Active</Tag>;
}

const plural = (count: number, one: string, many: string) => `${count.toLocaleString("en-IN")} ${count === 1 ? one : many}`;
