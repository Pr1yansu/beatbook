"use client";

import Image from "next/image";
import Link from "next/link";
import { Notice } from "@/components/Notice";
import { QueryStatus } from "@/components/QueryStatus";
import { fieldName, useConflicts } from "@/features/conflicts/conflicts";
import { statuses, useLatestOrders } from "@/features/orders/orders";
import { isAdmin, seesReports, settlesConflicts, useMe } from "@/features/session/session";
import { paise, time } from "@/lib/format";
import { FirstSteps } from "./FirstSteps";
import { RepTable } from "./RepTable";
import { useToday } from "./reports";
import { VisitMap } from "./VisitMap";

export function TodayOverview() {
  const { data: user } = useMe();
  const today = useToday();
  if (!user) return null;
  if (!seesReports(user)) return <Notice>Only managers and admins see every rep.</Notice>;
  if (!today.data) return <QueryStatus query={today} />;

  const { reps, visits } = today.data;
  if (reps.length === 0 && isAdmin(user)) return <FirstSteps />;

  const sum = (pick: (rep: (typeof reps)[number]) => number) => reps.reduce((total, rep) => total + pick(rep), 0);

  return (
    <div className="grid gap-4 xl:grid-cols-[minmax(0,1fr)_340px]">
      <div className="grid content-start gap-4">
        <section className="relative overflow-hidden rounded-[40px] bg-sky p-8 text-on-sky">
          <h1 className="text-3xl font-bold sm:text-4xl">
            {sum((rep) => rep.done)} of {sum((rep) => rep.planned)} visits done
          </h1>
          <p className="mt-1.5">{reps.length} reps on the road today</p>
          <p className="mt-4 inline-block rounded-3xl bg-white px-5 py-3 text-ink sm:absolute sm:top-6 sm:right-6 sm:mt-0">
            <span className="block text-sm text-muted">Ordered today</span>
            <span className="text-2xl font-bold">{paise(sum((rep) => rep.orderedPaise))}</span>
          </p>
          <Image src="/art/city.png" alt="" width={1000} height={418} priority className="mx-auto h-auto w-full max-w-2xl" />
        </section>
        <RepTable reps={reps} now={today.dataUpdatedAt} />
        <VisitMap visits={visits} />
      </div>
      <div className="grid content-start gap-4">
        {settlesConflicts(user) && <ConflictCard />}
        <LatestOrders />
      </div>
    </div>
  );
}

function ConflictCard() {
  const first = useConflicts().data?.[0];
  if (!first) return null;
  return (
    <section className="rounded-[36px] bg-butter p-6 text-on-butter">
      <h2 className="text-lg font-semibold">
        Two versions of the {fieldName(first)} for {first.recordName}
      </h2>
      <p className="mt-2">{first.repName} and the office both changed it.</p>
      <Link
        href="/conflicts"
        className="mt-4 grid min-h-12 place-items-center rounded-full bg-on-butter font-semibold text-white"
      >
        Choose one
      </Link>
    </section>
  );
}

function LatestOrders() {
  const orders = useLatestOrders();
  return (
    <section className="rounded-[36px] bg-white p-6">
      <h2 className="mb-4 text-xl font-semibold">Latest orders</h2>
      <QueryStatus query={orders} />
      <ul className="grid gap-4">
        {orders.data?.slice(0, 6).map((order) => (
          <li key={order.id} className="flex justify-between gap-3">
            <span className="min-w-0">
              <span className="block truncate font-semibold">{order.customerName}</span>
              <span className="text-sm text-muted">
                {order.repName.split(" ")[0]}, {time(order.placedAt)}
              </span>
            </span>
            <span className="text-right">
              <span className="block font-bold">{paise(order.totalPaise)}</span>
              <span className="text-sm text-muted">{statuses[order.status].name}</span>
            </span>
          </li>
        ))}
      </ul>
      <Link
        href="/orders"
        className="mt-5 grid min-h-12 place-items-center rounded-full bg-quiet font-semibold text-primary hover:bg-sky"
      >
        See all orders
      </Link>
    </section>
  );
}
