"use client";

import { useState } from "react";
import { BarChart } from "@/components/BarChart";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { seesReports, useMe } from "@/features/session/session";
import { paise, rupees, shortDate } from "@/lib/format";
import { useSales, type Total } from "./reports";

const PERIODS = [7, 30, 90];

export function SalesOverview() {
  const { data: user } = useMe();
  return user && seesReports(user) ? <Sales /> : <Notice>Only managers and admins see sales.</Notice>;
}

function Sales() {
  const [days, setDays] = useState(30);
  const sales = useSales(days);
  const total = sales.data?.days.reduce((sum, day) => sum + day.totalPaise, 0) ?? 0;

  return (
    <div className="grid gap-4">
      <PageTitle
        title={sales.data ? `${wholeRupees(total)} in ${days} days` : "Sales"}
        action={
          <div role="group" aria-label="Period" className="flex gap-1 rounded-full bg-white p-1">
            {PERIODS.map((period) => (
              <button
                key={period}
                type="button"
                aria-pressed={period === days}
                onClick={() => setDays(period)}
                className={`min-h-11 rounded-full px-4 font-semibold ${period === days ? "bg-primary text-white" : "text-muted hover:bg-surface"}`}
              >
                {period} days
              </button>
            ))}
          </div>
        }
      >
        {sales.data && comparison(total, sales.data.previousTotalPaise, days)}
      </PageTitle>
      <QueryStatus query={sales} />
      {sales.data && (
        <>
          <section className="rounded-[36px] bg-white p-7">
            <h2 className="mb-7 text-xl font-semibold">Orders by day</h2>
            <BarChart
              summary={`Value of orders on each of the last ${days} days`}
              format={wholeRupees}
              bars={sales.data.days.map((day) => ({
                label: shortDate(day.day),
                value: day.totalPaise,
                tooltip: `${shortDate(day.day)}: ${wholeRupees(day.totalPaise)}, ${day.orders} ${day.orders === 1 ? "order" : "orders"}`,
              }))}
            />
          </section>
          <div className="grid items-start gap-4 lg:grid-cols-2">
            <Totals title="By product" totals={sales.data.products} />
            <Totals title="By rep" totals={sales.data.reps} />
          </div>
        </>
      )}
    </div>
  );
}

function Totals({ title, totals }: { title: string; totals: Total[] }) {
  const largest = Math.max(...totals.map((total) => total.totalPaise), 1);
  return (
    <section className="rounded-[36px] bg-white p-7">
      <h2 className="mb-5 text-xl font-semibold">{title}</h2>
      {totals.length === 0 && <p className="text-muted">No orders in this period.</p>}
      <ul className="grid gap-4">
        {totals.map((total) => (
          <li key={total.name}>
            <span className="flex justify-between gap-4">
              <span>{total.name}</span>
              <span className="font-bold">{paise(total.totalPaise)}</span>
            </span>
            <span aria-hidden className="mt-1.5 block h-2 rounded-r bg-primary" style={{ width: `${(total.totalPaise / largest) * 100}%` }} />
          </li>
        ))}
      </ul>
    </section>
  );
}

const wholeRupees = (value: number) => rupees(Math.round(value / 100));

function comparison(total: number, previous: number, days: number) {
  if (previous === 0) return `Nothing was ordered in the ${days} days before.`;
  const direction = total >= previous ? "Up" : "Down";
  return `${direction} from ${wholeRupees(previous)} in the ${days} days before.`;
}
