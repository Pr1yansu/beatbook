"use client";

import { useState } from "react";
import { Button } from "@/components/Button";
import { Dialog } from "@/components/Dialog";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { Tag } from "@/components/Tag";
import { useMe } from "@/features/session/session";
import { phoneNumber, shortDate } from "@/lib/format";
import { RequestCard } from "./RequestCard";
import { type Request, useDecide, useRequests, whatsAppLink } from "./requests";

export function RequestList() {
  const { data: user } = useMe();
  return user?.platformOwner ? <Decisions /> : <Notice>Only whoever runs Beatbook sees this page.</Notice>;
}

function Decisions() {
  const requests = useRequests();
  const decide = useDecide();
  const [declining, setDeclining] = useState<Request>();
  const waiting = requests.data?.filter((request) => request.status === "WAITING") ?? [];
  const decided = requests.data?.filter((request) => request.status !== "WAITING") ?? [];
  const approved = decide.isSuccess && decide.variables.decision === "approve" ? decide.variables.request : undefined;

  return (
    <div className="grid grid-cols-1 gap-5">
      <PageTitle title={requests.data ? titleFor(waiting.length) : "Requests"}>
        A company can sign in once you approve it.
      </PageTitle>
      {decide.error && <Notice action={{ label: "Dismiss", onClick: decide.reset }}>{decide.error.message}</Notice>}
      {approved && (
        <div role="status" className="flex flex-wrap items-center justify-between gap-x-4 rounded-3xl bg-mint px-5 py-2 font-medium text-on-mint">
          <span className="py-1.5 wrap-anywhere">{approved.company} can sign in now.</span>
          <TellThem request={approved}>Tell {approved.person} on WhatsApp</TellThem>
        </div>
      )}
      <QueryStatus query={requests} />
      {waiting.length > 0 && (
        <ul className="grid gap-4 xl:grid-cols-2">
          {waiting.map((request) => (
            <RequestCard
              key={request.id}
              request={request}
              busy={decide.isPending}
              onApprove={() => decide.mutate({ request, decision: "approve" })}
              onDecline={() => setDeclining(request)}
            />
          ))}
        </ul>
      )}
      {decided.length > 0 && (
        <section className="grid gap-3">
          <h2 className="mt-3 text-xl font-bold">Decided</h2>
          <ul className="grid gap-1 rounded-[36px] bg-white p-3">
            {decided.map((request) => (
              <li
                key={request.id}
                className="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-4 gap-y-1 rounded-2xl bg-row px-5 py-3 md:grid-cols-[minmax(0,2fr)_minmax(0,2fr)_6rem_7rem]"
              >
                <span className="truncate font-semibold">{request.company}</span>
                <span className="order-last col-span-2 truncate text-muted md:order-none md:col-span-1">
                  {request.person}, {phoneNumber(request.phone)}
                </span>
                <span className="hidden text-muted md:block">{shortDate(request.decidedAt!)}</span>
                <Tag look={request.status === "APPROVED" ? "mint" : "quiet"}>
                  {request.status === "APPROVED" ? "Approved" : "Declined"}
                </Tag>
              </li>
            ))}
          </ul>
        </section>
      )}
      {declining && (
        <Dialog title={`Decline ${declining.company}?`} onClose={() => setDeclining(undefined)}>
          <p className="text-muted">{declining.person} sees that it was not approved, and can register again.</p>
          <div className="mt-7 flex flex-wrap gap-3">
            <Button
              look="danger"
              onClick={() => {
                decide.mutate({ request: declining, decision: "decline" });
                setDeclining(undefined);
              }}
            >
              Decline
            </Button>
            <Button look="quiet" onClick={() => setDeclining(undefined)}>
              Cancel
            </Button>
          </div>
        </Dialog>
      )}
    </div>
  );
}

function TellThem({ request, children }: { request: Request; children: React.ReactNode }) {
  return (
    <a
      href={whatsAppLink(request)}
      target="_blank"
      rel="noreferrer"
      className="inline-flex min-h-11 items-center font-bold underline underline-offset-4"
    >
      {children}
    </a>
  );
}

function titleFor(waiting: number) {
  if (waiting === 0) return "Nobody is waiting";
  return waiting === 1 ? "1 company is waiting" : `${waiting} companies are waiting`;
}
