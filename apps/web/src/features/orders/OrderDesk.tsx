"use client";

import { useState } from "react";
import { Avatar } from "@/components/Avatar";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { Tag } from "@/components/Tag";
import { movesOrders, seesOrders, useMe } from "@/features/session/session";
import { dateAndTime, paise } from "@/lib/format";
import { OrderDetails } from "./OrderDetails";
import { itemCount, statuses, useLatestOrders, type OrderSummary } from "./orders";

export function OrderDesk() {
  const { data: user } = useMe();
  if (!user || !seesOrders(user)) {
    return <Notice>Your orders are in the phone app.</Notice>;
  }
  return <Desk canMove={movesOrders(user)} />;
}

function Desk({ canMove }: { canMove: boolean }) {
  const orders = useLatestOrders();
  const [chosenId, setChosenId] = useState<string>();
  const list = orders.data ?? [];
  const chosen = list.find((order) => order.id === chosenId) ?? list[0];
  const toConfirm = list.filter((order) => order.status === "NEW").length;

  return (
    <div className="grid gap-5">
      <PageTitle title={orders.data ? `${toConfirm} ${toConfirm === 1 ? "order" : "orders"} to confirm` : "Orders"}>
        {canMove ? "Confirming sends the shop a WhatsApp message." : "The office confirms and packs these."}
      </PageTitle>
      <QueryStatus query={orders} />
      {orders.data && !chosen && <p className="rounded-[36px] bg-white p-8 text-muted">No orders yet.</p>}
      {chosen && (
        <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
          <ul className="grid max-h-[70dvh] gap-1 overflow-y-auto rounded-[40px] bg-white p-3" aria-label="Orders">
            {list.map((order) => (
              <OrderRow
                key={order.id}
                order={order}
                chosen={order.id === chosen.id}
                onChoose={() => setChosenId(order.id)}
              />
            ))}
          </ul>
          <OrderDetails key={chosen.id} order={chosen} canMove={canMove} />
        </div>
      )}
    </div>
  );
}

function OrderRow({ order, chosen, onChoose }: { order: OrderSummary; chosen: boolean; onChoose: () => void }) {
  const status = statuses[order.status];
  return (
    <li>
      <button
        type="button"
        onClick={onChoose}
        aria-pressed={chosen}
        className={`grid w-full grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-4 rounded-3xl px-4 py-3 text-left ${
          chosen ? "bg-sky" : "bg-row hover:bg-quiet"
        }`}
      >
        <Avatar name={order.repName} />
        <span className="min-w-0">
          <span className="block truncate font-semibold">{order.customerName}</span>
          <span className="block truncate text-sm text-muted">
            {itemCount(order)} items, {dateAndTime(order.placedAt)}
          </span>
        </span>
        <span className="grid justify-items-end gap-1">
          <span className="font-bold">{paise(order.totalPaise)}</span>
          <Tag look={status.look}>{status.name}</Tag>
        </span>
      </button>
    </li>
  );
}
