"use client";

import { useState } from "react";
import Image from "next/image";
import { BarChart } from "@/components/BarChart";
import { Icon } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { isAdmin, useMe } from "@/features/session/session";
import { dateAndTime } from "@/lib/format";
import { faultNames, useRuns, type Fault, type Report } from "./chaos";

const number = new Intl.NumberFormat("en-IN");

const events = {
  CLOCK: { name: "Clock set wrong", icon: "clock", look: "bg-butter text-on-butter" },
  KILLED: { name: "Server killed", icon: "power", look: "bg-peach text-on-peach" },
  RESTARTED: { name: "Server back", icon: "restart", look: "bg-mint text-on-mint" },
} as const;

export function ChaosLab() {
  const { data: user } = useMe();
  return user && isAdmin(user) ? <Runs /> : <Notice>Only admins see the Chaos lab.</Notice>;
}

function Runs() {
  const runs = useRuns();
  const [chosenId, setChosenId] = useState<string>();
  const chosen = runs.data?.find((run) => run.id === chosenId) ?? runs.data?.[0];

  if (!chosen) {
    return (
      <div className="grid gap-5">
        <PageTitle title="Chaos lab">
          Hundreds of unreliable phones against the real server, which gets killed on the way.
        </PageTitle>
        <QueryStatus query={runs} />
        {runs.data && (
          <p className="rounded-[36px] bg-white p-8">
            No runs yet. Start one with <code className="font-semibold">sh scripts/chaos.sh --record</code>
          </p>
        )}
      </div>
    );
  }

  return (
    <div className="grid gap-4">
      <Verdict report={chosen.report} />
      <Numbers report={chosen.report} />
      <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,1fr)_380px]">
        <SavedPerSecond report={chosen.report} />
        <WhatWentWrong report={chosen.report} />
      </div>
      <section className="rounded-[36px] bg-white p-7">
        <h2 className="mb-1 text-xl font-semibold">Recorded runs</h2>
        <p className="mb-4 text-muted">{chosen.report.setup}. The seed repeats a run&apos;s failures.</p>
        <ul className="flex flex-wrap gap-2">
          {runs.data?.map((run) => (
            <li key={run.id}>
              <button
                type="button"
                aria-pressed={run.id === chosen.id}
                onClick={() => setChosenId(run.id)}
                className={`min-h-12 rounded-full px-5 font-semibold ${run.id === chosen.id ? "bg-primary text-white" : "bg-surface hover:bg-quiet"}`}
              >
                {dateAndTime(run.ranAt)}, seed {run.report.seed}, {run.report.passed ? "passed" : "failed"}
              </button>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}

function Verdict({ report }: { report: Report }) {
  return (
    <section
      className={`flex flex-wrap items-center justify-between gap-6 rounded-[44px] p-8 sm:px-11 ${
        report.passed ? "bg-mint text-on-mint" : "bg-peach text-on-peach"
      }`}
    >
      <div className="max-w-2xl">
        <h1 className="text-3xl font-bold sm:text-[44px] sm:leading-tight">
          {report.passed ? "Nothing lost. Nothing doubled." : "This run broke a rule."}
        </h1>
        <p className="mt-3 text-lg">
          {number.format(report.made)} orders made on {number.format(report.phones)} phones.{" "}
          {number.format(report.saved)} saved, and {number.format(report.outOfStock)} told the product was sold out.
        </p>
        <p className="text-lg">{killed(report.outages.length)}</p>
        {report.problems.length > 0 && (
          <ul className="mt-4 list-disc pl-5 text-sm break-words">
            {report.problems.slice(0, 5).map((problem) => (
              <li key={problem}>{problem}</li>
            ))}
          </ul>
        )}
      </div>
      <Image
        src={report.passed ? "/art/shield.png" : "/art/labdown.png"}
        alt=""
        width={240}
        height={222}
        priority
        className="h-auto w-48"
      />
    </section>
  );
}

function killed(times: number) {
  if (times === 0) return "The server stayed up this time.";
  return `The server was killed ${times === 1 ? "once" : `${times} times`} in the middle and started again.`;
}

function Numbers({ report }: { report: Report }) {
  const tiles = [
    { label: "Orders lost", value: number.format(report.lost), note: `of ${number.format(report.made)} made` },
    { label: "Orders doubled", value: number.format(report.doubled), note: "however often they were sent" },
    { label: "Packs oversold", value: number.format(report.oversold), note: "though some ran out on purpose" },
    { label: "Typical sync", value: seconds(report.medianMillis), note: `95 in 100 within ${seconds(report.p95Millis)}` },
  ];
  return (
    <dl className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {tiles.map((tile) => (
        <div key={tile.label} className="rounded-[36px] bg-white p-7">
          <dt className="font-medium">{tile.label}</dt>
          <dd className="mt-1 text-4xl font-bold">{tile.value}</dd>
          <dd className="mt-1 text-sm text-muted">{tile.note}</dd>
        </div>
      ))}
    </dl>
  );
}

function SavedPerSecond({ report }: { report: Report }) {
  return (
    <section className="rounded-[36px] bg-white p-7">
      <h2 className="text-xl font-semibold">Orders saved per second</h2>
      <p className="mb-7 text-muted">
        {report.outages.length > 0
          ? `Empty while the server was down: ${report.outages.map((outage) => `${clock(outage.from)} to ${clock(outage.until)}`).join(", ")}.`
          : "As the phones heard back."}
      </p>
      <BarChart
        summary="Orders saved in each second of the run"
        format={(value) => number.format(value)}
        bars={report.savedPerSecond.map((saved, second) => ({
          label: clock(second),
          value: saved,
          tooltip: `${clock(second)}: ${number.format(saved)} saved`,
        }))}
      />
    </section>
  );
}

function WhatWentWrong({ report }: { report: Report }) {
  return (
    <section className="rounded-[36px] bg-white p-4">
      <h2 className="px-3 pt-3 pb-4 text-xl font-semibold">What went wrong on purpose</h2>
      <ul className="grid gap-1">
        {report.events.map((event) => {
          const { name, icon, look } = events[event.type];
          return (
            <li key={`${event.type} ${event.second}`} className="flex items-center gap-3 rounded-2xl bg-row px-4 py-3">
              <span className={`grid size-10 shrink-0 place-items-center rounded-full ${look}`}>
                <Icon name={icon} size={20} />
              </span>
              <span className="flex-1">
                <span className="block font-semibold">{name}</span>
                <span className="text-sm text-muted">{event.detail}</span>
              </span>
              <span className="text-sm text-muted">{clock(event.second)}</span>
            </li>
          );
        })}
        {Object.entries(report.faults).map(([fault, count]) => (
          <li key={fault} className="flex justify-between gap-3 rounded-2xl bg-row px-4 py-3">
            <span>{faultNames[fault as Fault]}</span>
            <span className="font-bold">{number.format(count)}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}

const seconds = (millis: number) => `${(millis / 1000).toFixed(1)} s`;

const clock = (second: number) =>
  `${Math.floor(second / 60)}:${String(Math.floor(second % 60)).padStart(2, "0")}`;
