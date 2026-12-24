"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Avatar } from "@/components/Avatar";
import { Button } from "@/components/Button";
import { Dialog } from "@/components/Dialog";
import { Icon } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { phoneNumber } from "@/lib/format";
import { useDebounced } from "@/lib/useDebounced";
import { CustomerForm } from "./CustomerForm";
import { useCustomers, type Customer } from "./customers";

export function CustomerList() {
  const router = useRouter();
  const [search, setSearch] = useState("");
  const [adding, setAdding] = useState(false);
  const name = useDebounced(search.trim(), 250);
  const customers = useCustomers(name);

  const pages = customers.data?.pages ?? [];
  const shown = pages.flatMap((page) => page.items);
  const total = pages.at(-1)?.total ?? 0;

  return (
    <div className="grid gap-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-3xl font-bold sm:text-4xl">
          {customers.data ? `${total} ${total === 1 ? "customer" : "customers"}` : "Customers"}
        </h1>
        <Button onClick={() => setAdding(true)} className="flex items-center gap-2 pl-4">
          <Icon name="add" /> Add customer
        </Button>
      </div>

      <label className="flex max-w-xl items-center gap-3.5 rounded-full bg-white px-5 text-muted focus-within:outline-3 focus-within:outline-primary">
        <Icon name="search" />
        <span className="sr-only">Search customers by name</span>
        <input
          type="search"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search by shop name"
          className="min-h-13 w-full bg-transparent text-ink outline-none placeholder:text-muted"
        />
      </label>

      {customers.error && (
        <Notice action={{ label: "Try again", onClick: () => customers.refetch() }}>{customers.error.message}</Notice>
      )}
      {customers.isPending && <p className="text-muted">Loading customers…</p>}
      {customers.data && shown.length === 0 && (
        <p className="rounded-[36px] bg-white p-8 text-muted">
          {name ? `No shop matches "${name}".` : "No customers yet. Add one, or win a lead."}
        </p>
      )}
      {shown.length > 0 && (
        <ul className="grid gap-1 overflow-hidden rounded-[36px] bg-white p-3">
          {shown.map((customer) => (
            <CustomerRow key={customer.id} customer={customer} />
          ))}
        </ul>
      )}
      {customers.hasNextPage && (
        <Button
          look="quiet"
          className="justify-self-center"
          disabled={customers.isFetchingNextPage}
          onClick={() => customers.fetchNextPage()}
        >
          {customers.isFetchingNextPage ? "Loading…" : "Show more"}
        </Button>
      )}

      {adding && (
        <Dialog title="Add a customer" onClose={() => setAdding(false)}>
          <CustomerForm onSaved={(customer) => router.push(`/customers/${customer.id}`)} />
        </Dialog>
      )}
    </div>
  );
}

function CustomerRow({ customer }: { customer: Customer }) {
  return (
    <li>
      <Link
        href={`/customers/${customer.id}`}
        className="grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-4 rounded-2xl bg-row px-4 py-3.5 hover:bg-sky md:grid-cols-[auto_minmax(0,2fr)_minmax(0,1fr)_9rem_auto]"
      >
        <Avatar name={customer.name} />
        <span className="min-w-0">
          <span className="block truncate font-semibold">{customer.name}</span>
          <span className="block truncate text-sm text-muted">{customer.ownerName ?? "No owner's name yet"}</span>
        </span>
        <span className="hidden truncate text-muted md:block">{customer.area}</span>
        <span className="hidden text-muted md:block">{customer.phone && phoneNumber(customer.phone)}</span>
        <Icon name="next" />
      </Link>
    </li>
  );
}
