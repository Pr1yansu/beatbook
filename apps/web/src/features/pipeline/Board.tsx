"use client";

import { useState } from "react";
import {
  DndContext,
  DragOverlay,
  MouseSensor,
  TouchSensor,
  pointerWithin,
  useSensor,
  useSensors,
  type DragEndEvent,
} from "@dnd-kit/core";
import { Button } from "@/components/Button";
import { Dialog } from "@/components/Dialog";
import { Icon } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { canChangeLeads, canSeePipeline, useMe } from "@/features/session/session";
import { rupees } from "@/lib/format";
import { Column } from "./Column";
import { LeadCard } from "./LeadCard";
import { LeadDialog } from "./LeadDialog";
import { LeadForm } from "./LeadForm";
import { stageNames, useLeads, useMoveLead, type Lead, type Stage } from "./leads";

const COLUMNS: Stage[] = ["NEW", "CONTACTED", "QUOTED", "WON"];

export function Board() {
  const { data: user } = useMe();
  const leads = useLeads();
  const move = useMoveLead();

  const [draggedId, setDraggedId] = useState<string>();
  const [openId, setOpenId] = useState<string>();
  const [winning, setWinning] = useState<Lead>();
  const [adding, setAdding] = useState(false);
  const [justLost, setJustLost] = useState<Lead>();

  // A short pull starts a drag, so a plain click still opens the lead and a swipe still scrolls.
  const sensors = useSensors(
    useSensor(MouseSensor, { activationConstraint: { distance: 6 } }),
    useSensor(TouchSensor, { activationConstraint: { delay: 200, tolerance: 6 } }),
  );

  if (!user) {
    return null;
  }
  if (!canSeePipeline(user)) {
    return <Notice>Your role does not include the pipeline.</Notice>;
  }
  if (!leads.data) {
    return leads.error ? (
      <Notice action={{ label: "Try again", onClick: () => leads.refetch() }}>{leads.error.message}</Notice>
    ) : (
      <p className="text-muted">Loading leads…</p>
    );
  }

  const board = leads.data;
  const canChange = canChangeLeads(user);
  const dragged = board.find((lead) => lead.id === draggedId);
  const open = board.find((lead) => lead.id === openId);
  const openValue = board
    .filter((lead) => lead.stage !== "WON" && lead.stage !== "LOST")
    .reduce((total, lead) => total + lead.valueRupees, 0);

  function requestMove(lead: Lead, to: Stage) {
    if (to === "WON") {
      setWinning(lead);
    } else {
      startMove(lead, to);
    }
  }

  function startMove(lead: Lead, to: Stage) {
    setOpenId(undefined);
    setWinning(undefined);
    setJustLost(undefined);
    move.mutate({ lead, to }, { onSuccess: (moved) => to === "LOST" && setJustLost(moved) });
  }

  function drop({ over }: DragEndEvent) {
    setDraggedId(undefined);
    const to = over?.id as Stage | undefined;
    if (dragged && to && dragged.nextStages.includes(to)) {
      requestMove(dragged, to);
    }
  }

  return (
    <div className="grid gap-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold sm:text-4xl">{rupees(openValue)} in open leads</h1>
          <p className="mt-1.5 text-muted">
            {canChange ? "Drag a card to move it, or open it to edit." : "Open a card to see its history."}
          </p>
        </div>
        {canChange && (
          <Button onClick={() => setAdding(true)} className="flex items-center gap-2 pl-4">
            <Icon name="add" /> Add lead
          </Button>
        )}
      </div>

      {move.error && <Notice action={{ label: "Dismiss", onClick: move.reset }}>{move.error.message}</Notice>}
      {leads.error && <Notice>Could not refresh the board. Showing what was loaded last.</Notice>}
      {justLost && (
        <Notice
          look="info"
          action={{ label: "Move to Contacted", onClick: () => startMove(justLost, "CONTACTED") }}
        >
          {justLost.name} is marked lost.
        </Notice>
      )}

      <DndContext
        sensors={sensors}
        collisionDetection={pointerWithin}
        onDragStart={({ active }) => setDraggedId(String(active.id))}
        onDragCancel={() => setDraggedId(undefined)}
        onDragEnd={drop}
      >
        <div className="-mx-4 flex gap-4 overflow-x-auto px-4 pb-4 lg:mx-0 lg:px-0">
          {COLUMNS.map((stage) => (
            <Column
              key={stage}
              stage={stage}
              leads={board.filter((lead) => lead.stage === stage)}
              canDrag={canChange}
              refusesDrop={dragged !== undefined && dragged.stage !== stage && !dragged.nextStages.includes(stage)}
              onOpen={(lead) => setOpenId(lead.id)}
            />
          ))}
        </div>
        <DragOverlay>{dragged && <LeadCard lead={dragged} lifted />}</DragOverlay>
      </DndContext>

      {adding && (
        <Dialog title="Add a lead" onClose={() => setAdding(false)}>
          <LeadForm user={user} onSaved={() => setAdding(false)} />
        </Dialog>
      )}
      {open && !winning && (
        <LeadDialog
          lead={open}
          user={user}
          onMove={(to) => requestMove(open, to)}
          onClose={() => setOpenId(undefined)}
        />
      )}
      {winning && (
        <Dialog title={`Mark ${winning.name} as won?`} onClose={() => setWinning(undefined)}>
          <p className="text-muted">
            It becomes a customer straight away, and the lead can no longer move out of {stageNames.WON}.
          </p>
          <div className="mt-7 flex flex-wrap gap-3">
            <Button onClick={() => startMove(winning, "WON")}>Mark as won</Button>
            <Button look="quiet" onClick={() => setWinning(undefined)}>
              Not yet
            </Button>
          </div>
        </Dialog>
      )}
    </div>
  );
}
