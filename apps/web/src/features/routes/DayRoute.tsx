import { useState } from "react";
import { Button } from "@/components/Button";
import { Icon, type IconName } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { useCustomers } from "@/features/customers/customers";
import { useDebounced } from "@/lib/useDebounced";
import { useSaveRoute, weekdays, type Stop } from "./routes";

type Props = { repId: string; weekday: number; saved: Stop[] };

/** Changes stay on this page until they are saved together. */
export function DayRoute({ repId, weekday, saved }: Props) {
  const [stops, setStops] = useState(saved);
  const save = useSaveRoute(repId, weekday);
  const changed = stops.map((stop) => stop.id).join() !== saved.map((stop) => stop.id).join();

  function swap(index: number, other: number) {
    const next = [...stops];
    [next[index], next[other]] = [next[other], next[index]];
    setStops(next);
  }

  return (
    <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-2">
      <section className="rounded-[36px] bg-white p-4">
        <h2 className="px-3 pt-3 pb-4 text-xl font-semibold">
          {stops.length} {stops.length === 1 ? "shop" : "shops"} on {weekdays[weekday - 1]}
        </h2>
        {stops.length === 0 && <p className="px-3 pb-3 text-muted">Nothing planned. Add shops from the list.</p>}
        <ol className="grid grid-cols-1 gap-1">
          {stops.map((stop, index) => (
            <li key={stop.id} className="flex items-center gap-3 rounded-2xl bg-row py-2 pr-2 pl-4">
              <span aria-hidden className="grid size-9 shrink-0 place-items-center rounded-full bg-quiet font-bold">
                {index + 1}
              </span>
              <ShopName stop={stop} />
              <SmallButton icon="up" label={`Move ${stop.name} up`} disabled={index === 0} onClick={() => swap(index, index - 1)} />
              <SmallButton
                icon="down"
                label={`Move ${stop.name} down`}
                disabled={index === stops.length - 1}
                onClick={() => swap(index, index + 1)}
              />
              <SmallButton
                icon="close"
                label={`Remove ${stop.name}`}
                onClick={() => setStops(stops.filter((other) => other.id !== stop.id))}
              />
            </li>
          ))}
        </ol>
        <div className="grid gap-3 p-3 pt-5">
          {save.error && <Notice>{save.error.message}</Notice>}
          {save.isSuccess && !changed && <Notice look="info">Saved.</Notice>}
          <Button disabled={!changed || save.isPending} onClick={() => save.mutate(stops)}>
            {save.isPending ? "Saving…" : "Save route"}
          </Button>
        </div>
      </section>
      <ShopPicker chosen={stops} onAdd={(stop) => setStops([...stops, stop])} />
    </div>
  );
}

function ShopPicker({ chosen, onAdd }: { chosen: Stop[]; onAdd: (stop: Stop) => void }) {
  const [search, setSearch] = useState("");
  const customers = useCustomers(useDebounced(search.trim(), 250));
  const taken = new Set(chosen.map((stop) => stop.id));
  const found = customers.data?.pages[0].items.filter((shop) => !taken.has(shop.id)).slice(0, 12) ?? [];

  return (
    <section className="rounded-[36px] bg-white p-4">
      <h2 className="px-3 pt-3 pb-4 text-xl font-semibold">Add a shop</h2>
      <input
        type="search"
        aria-label="Search shops by name"
        placeholder="Search by shop name"
        value={search}
        onChange={(event) => setSearch(event.target.value)}
        className="mb-3 min-h-12 w-full rounded-full bg-surface px-5"
      />
      {customers.error && <Notice>{customers.error.message}</Notice>}
      <ul className="grid grid-cols-1 gap-1">
        {found.map((shop) => (
          <li key={shop.id} className="flex items-center gap-3 rounded-2xl bg-row py-2 pr-2 pl-4">
            <ShopName stop={shop} />
            <SmallButton icon="add" label={`Add ${shop.name}`} onClick={() => onAdd(shop)} />
          </li>
        ))}
      </ul>
    </section>
  );
}

function ShopName({ stop }: { stop: Stop }) {
  return (
    <span className="min-w-0 flex-1">
      <span className="block truncate font-semibold">{stop.name}</span>
      <span className="block truncate text-sm text-muted">{[stop.address, stop.area].filter(Boolean).join(", ")}</span>
    </span>
  );
}

type SmallButtonProps = { icon: IconName; label: string; disabled?: boolean; onClick: () => void };

function SmallButton({ icon, label, ...props }: SmallButtonProps) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      className="grid size-11 shrink-0 place-items-center rounded-full text-primary hover:bg-quiet disabled:opacity-30"
      {...props}
    >
      <Icon name={icon} size={20} />
    </button>
  );
}
