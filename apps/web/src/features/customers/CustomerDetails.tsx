"use client";

import { useState } from "react";
import Image from "next/image";
import Link from "next/link";
import { Icon } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { phoneNumber } from "@/lib/format";
import { CustomerForm } from "./CustomerForm";
import { useCustomer } from "./customers";
import { Timeline } from "./Timeline";

export function CustomerDetails({ id }: { id: string }) {
  const { data: customer, error, refetch } = useCustomer(id);
  const [formNumber, setFormNumber] = useState(0);
  const [saved, setSaved] = useState(false);

  /** A new key gives a fresh form, filled with whatever is now stored. */
  function resetForm() {
    setFormNumber((number) => number + 1);
  }

  async function showLatest() {
    await refetch();
    setSaved(false);
    resetForm();
  }

  return (
    <div className="grid gap-5">
      <Link href="/customers" className="flex min-h-11 items-center gap-2 justify-self-start font-semibold text-primary">
        <Icon name="back" /> All customers
      </Link>
      {error && <Notice action={{ label: "Try again", onClick: () => refetch() }}>{error.message}</Notice>}
      {!customer && !error && <p className="text-muted">Loading…</p>}
      {customer && (
        <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-[380px_minmax(0,1fr)]">
          <div className="grid grid-cols-1 gap-4">
            <section className="rounded-[44px] bg-sky p-8 text-on-sky">
              <Image src="/art/shop.png" alt="" width={300} height={277} priority className="mx-auto h-auto w-60" />
              <h1 className="mt-4 text-3xl font-bold break-words">{customer.name}</h1>
              <p className="mt-2">{[customer.address, customer.area].filter(Boolean).join(", ") || "No address yet"}</p>
              <p className="mt-2 font-semibold">
                {[customer.ownerName, customer.phone && phoneNumber(customer.phone)].filter(Boolean).join(", ")}
              </p>
            </section>
            <section className="rounded-[44px] bg-white p-6 sm:p-9">
              <h2 className="mb-5 text-2xl font-semibold">Shop details</h2>
              {saved && (
                <div className="mb-5">
                  <Notice look="info">Saved.</Notice>
                </div>
              )}
              <CustomerForm
                key={formNumber}
                customer={customer}
                onReload={showLatest}
                onSaved={() => {
                  setSaved(true);
                  resetForm();
                }}
              />
            </section>
          </div>
          <Timeline customerId={id} />
        </div>
      )}
    </div>
  );
}
