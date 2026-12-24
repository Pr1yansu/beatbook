import { Icon, type IconName } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { itemCount, statuses } from "@/features/orders/orders";
import { seesOrders, useMe } from "@/features/session/session";
import { dateAndTime, paise } from "@/lib/format";
import { useReply, useTimeline, type Message, type TimelineEntry, type Visit } from "./events";

const outcomes: Record<Visit["outcome"], string> = {
  ORDERED: "Took an order.",
  CLOSED: "The shop was closed.",
  NO_NEED: "Needed nothing.",
};

const deliveries: Record<Message["status"], string> = {
  QUEUED: "Sending",
  SENT: "Sent",
  DELIVERED: "Delivered",
  READ: "Read",
  FAILED: "Could not be sent",
  RECEIVED: "WhatsApp",
};

export function Timeline({ customerId }: { customerId: string }) {
  const { data: user } = useMe();
  const { entries, canReply, loading, error } = useTimeline(customerId);

  return (
    <section aria-label="Timeline" className="rounded-[44px] bg-white p-6 sm:p-9">
      <h2 className="mb-5 text-2xl font-semibold">What happened</h2>
      {error && <Notice>{error.message}</Notice>}
      {loading && !error && <p className="text-muted">Loading…</p>}
      {!loading && entries.length === 0 && <p className="text-muted">No visits, orders or messages yet.</p>}
      {canReply && user && seesOrders(user) && <ReplyForm customerId={customerId} />}
      <ol className="grid gap-4">
        {entries.map((entry) => (
          <li key={entryId(entry)}>
            <Entry entry={entry} />
          </li>
        ))}
      </ol>
    </section>
  );
}

function entryId(entry: TimelineEntry) {
  switch (entry.type) {
    case "visit":
      return entry.visit.id;
    case "order":
      return entry.order.id;
    case "message":
      return entry.message.id;
  }
}

function Entry({ entry }: { entry: TimelineEntry }) {
  switch (entry.type) {
    case "visit":
      return (
        <Event icon="pin" look="bg-mint text-on-mint" title={`${entry.visit.repName} visited`} at={entry.at}>
          {outcomes[entry.visit.outcome]} {entry.visit.note}
        </Event>
      );
    case "order":
      return (
        <Event icon="bag" look="bg-sky text-on-sky" title={`Order for ${paise(entry.order.totalPaise)}`} at={entry.at}>
          {itemCount(entry.order)} items, {statuses[entry.order.status].name.toLowerCase()}
        </Event>
      );
    case "message":
      return <Bubble message={entry.message} />;
  }
}

type EventProps = { icon: IconName; look: string; title: string; at: string; children: React.ReactNode };

function Event({ icon, look, title, at, children }: EventProps) {
  return (
    <div className="flex gap-4">
      <span className={`grid size-11 shrink-0 place-items-center rounded-full ${look}`}>
        <Icon name={icon} size={22} />
      </span>
      <div className="min-w-0 flex-1">
        <p className="font-semibold">{title}</p>
        <p className="break-words text-muted">{children}</p>
      </div>
      <time dateTime={at} className="text-sm text-muted">
        {dateAndTime(at)}
      </time>
    </div>
  );
}

function Bubble({ message }: { message: Message }) {
  const ours = message.direction === "OUT";
  return (
    <div className={`w-fit max-w-[85%] rounded-[28px] px-5 py-3 ${ours ? "ml-auto bg-mint text-on-mint" : "ml-15 bg-surface"}`}>
      <p className="break-words whitespace-pre-line">{message.body}</p>
      <p className={`mt-1 text-sm ${ours ? "text-right" : "text-muted"}`}>
        {deliveries[message.status]}, {dateAndTime(message.createdAt)}
      </p>
    </div>
  );
}

function ReplyForm({ customerId }: { customerId: string }) {
  const reply = useReply(customerId);

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const text = String(new FormData(form).get("text")).trim();
    if (text) {
      reply.mutate(text, { onSuccess: () => form.reset() });
    }
  }

  return (
    <form onSubmit={submit} className="mb-6 grid gap-2">
      <div className="flex gap-2">
        <input
          name="text"
          aria-label="Reply on WhatsApp"
          placeholder="Reply on WhatsApp"
          autoComplete="off"
          maxLength={1000}
          className="min-h-13 min-w-0 flex-1 rounded-full bg-surface px-5"
        />
        <button
          type="submit"
          aria-label="Send"
          disabled={reply.isPending}
          className="grid size-13 shrink-0 place-items-center rounded-3xl bg-primary text-white hover:bg-primary-dark disabled:opacity-60"
        >
          <Icon name="send" />
        </button>
      </div>
      {reply.error && <Notice>{reply.error.message}</Notice>}
    </form>
  );
}
