"use client";

import { useState } from "react";
import { BarChart } from "@/components/BarChart";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { Periods } from "@/components/Periods";
import { QueryStatus } from "@/components/QueryStatus";
import { useMe } from "@/features/session/session";
import { shortDate, wholeRupees } from "@/lib/format";
import { Companies } from "./Companies";
import { PhonesAndMessages } from "./PhonesAndMessages";
import { usePlatform, type PlatformReport } from "./report";

/** All companies together, for whoever runs Beatbook. */
export function Platform() {
  const { data: user } = useMe();
  return user?.platformOwner ? <Report /> : <Notice>Only whoever runs Beatbook sees this page.</Notice>;
}

function Report() {
  const [days, setDays] = useState(30);
  const report = usePlatform(days);
  const total = report.data ? totals(report.data) : null;

  return (
    <div className="grid gap-4">
      <PageTitle
        title={total ? `${wholeRupees(total.salesPaise)} in ${days} days` : "All companies"}
        action={<Periods days={days} onChange={setDays} />}
      >
        {report.data && total && `All companies together, without the demo. ${change(total.salesPaise, report.data.previous.salesPaise, days)}`}
      </PageTitle>
      <QueryStatus query={report} />
      {report.data && total && (
        <>
          <dl className="grid grid-cols-2 gap-4 xl:grid-cols-4">
            <Tile name="Companies at work" value={`${total.companies} of ${report.data.companies.length}`}>
              took at least one order
            </Tile>
            <Tile name="Reps at work" value={count(total.reps)}>
              visited at least one shop
            </Tile>
            <Tile name="Orders" value={count(total.orders)}>
              {change(total.orders, report.data.previous.orders, days)}
            </Tile>
            <Tile name="Shop visits" value={count(total.visits)}>
              {change(total.visits, report.data.previous.visits, days)}
            </Tile>
          </dl>
          <div className="grid gap-4 xl:grid-cols-2">
            <section className="rounded-[36px] bg-white p-7">
              <h2 className="mb-7 text-xl font-semibold">Sales by day</h2>
              <BarChart
                summary={`Value of all orders on each of the last ${days} days`}
                format={wholeRupees}
                bars={report.data.days.map((day) => ({
                  label: shortDate(day.day),
                  value: day.salesPaise,
                  tooltip: `${shortDate(day.day)}: ${wholeRupees(day.salesPaise)}, ${plural(day.orders, "order")}`,
                }))}
              />
            </section>
            <section className="rounded-[36px] bg-white p-7">
              <h2 className="mb-7 text-xl font-semibold">Reps at work by day</h2>
              <BarChart
                summary={`Reps who visited a shop on each of the last ${days} days`}
                format={count}
                bars={report.data.days.map((day) => ({
                  label: shortDate(day.day),
                  value: day.people,
                  tooltip: `${shortDate(day.day)}: ${plural(day.people, "rep")}, ${plural(day.visits, "visit")}`,
                }))}
              />
            </section>
          </div>
          <Companies companies={report.data.companies} />
          <PhonesAndMessages health={report.data.health} />
        </>
      )}
    </div>
  );
}

function Tile({ name, value, children }: { name: string; value: string; children: React.ReactNode }) {
  return (
    <div className="flex flex-col rounded-[28px] bg-white p-5 sm:p-6">
      <dt className="text-muted">{name}</dt>
      <dd className="mt-1 text-3xl font-bold">{value}</dd>
      <dd className="mt-1 text-sm text-muted">{children}</dd>
    </div>
  );
}

function totals({ days, companies }: PlatformReport) {
  const sum = (values: number[]) => values.reduce((total, value) => total + value, 0);
  return {
    orders: sum(days.map((day) => day.orders)),
    salesPaise: sum(days.map((day) => day.salesPaise)),
    visits: sum(days.map((day) => day.visits)),
    reps: sum(companies.map((company) => company.working)),
    companies: companies.filter((company) => company.orders > 0).length,
  };
}

const count = (value: number) => value.toLocaleString("en-IN");

const plural = (value: number, word: string) => `${count(value)} ${word}${value === 1 ? "" : "s"}`;

function change(now: number, before: number, days: number) {
  if (before === 0) return `Nothing in the ${days} days before.`;
  const percent = Math.round((now / before - 1) * 100);
  if (percent === 0) return `The same as in the ${days} days before.`;
  return `${percent > 0 ? "Up" : "Down"} ${count(Math.abs(percent))}% on the ${days} days before.`;
}
