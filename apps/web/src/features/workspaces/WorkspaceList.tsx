"use client";

import { useState } from "react";
import Link from "next/link";
import { Button } from "@/components/Button";
import { Dialog } from "@/components/Dialog";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { useWaiting } from "@/features/requests/requests";
import { useMe } from "@/features/session/session";
import { usePause, useWorkspaces, type Workspace } from "./workspaces";
import { WorkspaceRow } from "./WorkspaceRow";

export function WorkspaceList() {
  const { data: user } = useMe();
  return user?.platformOwner ? <Workspaces /> : <Notice>Only whoever runs Beatbook sees this page.</Notice>;
}

function Workspaces() {
  const workspaces = useWorkspaces();
  const waiting = useWaiting();
  const pause = usePause();
  const [pausing, setPausing] = useState<Workspace>();

  return (
    <div className="grid grid-cols-1 gap-5">
      <PageTitle title={workspaces.data ? titleFor(workspaces.data) : "Companies"} action={<CopyLink />}>
        Each one works in a workspace of its own. Nobody sees another company&apos;s shops or orders, not even you.
      </PageTitle>
      {waiting > 0 && (
        <Link
          href="/requests"
          className="flex flex-wrap items-center justify-between gap-x-4 rounded-3xl bg-butter px-6 py-4 font-semibold text-on-butter transition hover:brightness-95"
        >
          {waiting === 1 ? "1 company waits for your approval" : `${waiting} companies wait for your approval`}
          <span className="underline underline-offset-4">Decide</span>
        </Link>
      )}
      {pause.error && <Notice action={{ label: "Dismiss", onClick: pause.reset }}>{pause.error.message}</Notice>}
      <QueryStatus query={workspaces} />
      {workspaces.data && (
        <ul className="grid gap-1 rounded-[36px] bg-white p-3">
          {workspaces.data.map((workspace) => (
            <WorkspaceRow
              key={workspace.id}
              workspace={workspace}
              busy={pause.isPending}
              onPause={() => setPausing(workspace)}
              onReopen={() => pause.mutate({ workspace, pause: false })}
            />
          ))}
        </ul>
      )}
      {pausing && (
        <Dialog title={`Pause ${pausing.name}?`} onClose={() => setPausing(undefined)}>
          <p className="text-muted">
            Nobody there can sign in until you open it again. Whoever is signed in now is out within 15 minutes. Nothing
            is deleted, and orders on their phones wait there.
          </p>
          <div className="mt-7 flex flex-wrap gap-3">
            <Button
              look="danger"
              onClick={() => {
                pause.mutate({ workspace: pausing, pause: true });
                setPausing(undefined);
              }}
            >
              Pause
            </Button>
            <Button look="quiet" onClick={() => setPausing(undefined)}>
              Cancel
            </Button>
          </div>
        </Dialog>
      )}
    </div>
  );
}

/** Companies register themselves, so inviting one only takes the address. */
function CopyLink() {
  const [copied, setCopied] = useState(false);

  async function copy() {
    await navigator.clipboard.writeText(`${window.location.origin}/register`);
    setCopied(true);
    setTimeout(() => setCopied(false), 2500);
  }

  return (
    <Button onClick={copy}>
      <span role="status">{copied ? "Link copied" : "Copy sign-up link"}</span>
    </Button>
  );
}

/** The demo is no customer, so it doesn't count. */
function titleFor(workspaces: Workspace[]) {
  const count = workspaces.filter((workspace) => !workspace.demo).length;
  return count === 1 ? "1 company" : `${count} companies`;
}
