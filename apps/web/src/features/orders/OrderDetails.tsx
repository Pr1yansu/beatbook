import Link from "next/link";
import { Button } from "@/components/Button";
import { Notice } from "@/components/Notice";
import { Tag } from "@/components/Tag";
import { dateAndTime, paise } from "@/lib/format";
import { statuses, useMoveOrder, type OrderStatus, type OrderSummary } from "./orders";

const nextSteps: Partial<Record<OrderStatus, { status: OrderStatus; label: string }>> = {
  NEW: { status: "CONFIRMED", label: "Confirm and tell the shop" },
  CONFIRMED: { status: "PACKED", label: "Mark as packed" },
};

export function OrderDetails({ order, canMove }: { order: OrderSummary; canMove: boolean }) {
  const move = useMoveOrder();
  const next = canMove ? nextSteps[order.status] : undefined;

  return (
    <section aria-label="Order details" className="grid gap-5 rounded-[40px] bg-white p-4">
      <div className="flex items-start justify-between gap-4 px-4 pt-4">
        <div className="min-w-0">
          <h2 className="text-2xl font-bold break-words">
            <Link href={`/customers/${order.customerId}`} className="hover:underline">
              {order.customerName}
            </Link>
          </h2>
          <p className="mt-1 text-muted">
            Ordered by {order.repName}, {dateAndTime(order.placedAt)}
          </p>
          {arrivedLate(order) && <p className="text-muted">Sent when signal returned, {dateAndTime(order.receivedAt)}</p>}
        </div>
        <Tag look={statuses[order.status].look}>{statuses[order.status].name}</Tag>
      </div>

      <ul className="grid gap-1">
        {order.lines.map((line) => (
          <li
            key={line.productId}
            className="grid grid-cols-[minmax(0,1fr)_auto_6rem] items-center gap-4 rounded-2xl bg-row px-4 py-3.5"
          >
            <span>
              <span className="block font-semibold">{line.productName}</span>
              <span className="text-sm text-muted">{paise(line.pricePaise)} each</span>
            </span>
            <span className="text-muted">× {line.quantity}</span>
            <span className="text-right font-bold">{paise(line.totalPaise)}</span>
          </li>
        ))}
      </ul>
      <p className="flex items-baseline justify-between px-4 font-semibold">
        Total <span className="text-3xl font-bold">{paise(order.totalPaise)}</span>
      </p>

      {move.error && <Notice action={{ label: "Dismiss", onClick: move.reset }}>{move.error.message}</Notice>}
      {next && (
        <Button
          className="min-h-15 text-lg"
          disabled={move.isPending}
          onClick={() => move.mutate({ id: order.id, status: next.status })}
        >
          {move.isPending ? "Saving…" : next.label}
        </Button>
      )}
    </section>
  );
}

function arrivedLate(order: OrderSummary) {
  const minutes = (Date.parse(order.receivedAt) - Date.parse(order.placedAt)) / 60_000;
  return minutes > 5;
}
