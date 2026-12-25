"use client";

import { useState } from "react";
import Image from "next/image";
import { Button } from "@/components/Button";
import { Icon } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { isAdmin, movesOrders, seesOrders, useMe } from "@/features/session/session";
import { paise } from "@/lib/format";
import { ProductDialog, type Task } from "./ProductDialog";
import { useProducts, type Category, type Product } from "./products";

const RUNNING_LOW = 20;

const pictures: Record<Category, { src: string; background: string }> = {
  OIL: { src: "/art/oil.png", background: "bg-butter" },
  PULSES: { src: "/art/dal.png", background: "bg-peach" },
  SOAP: { src: "/art/soap.png", background: "bg-sky" },
};

export function ProductGrid() {
  const { data: user } = useMe();
  const products = useProducts();
  const [task, setTask] = useState<Task>();
  if (!user || !seesOrders(user)) return <Notice>Products are in the phone app.</Notice>;

  return (
    <div className="grid gap-5">
      <PageTitle
        title={products.data ? (products.data.length === 1 ? "1 product" : `${products.data.length} products`) : "Products"}
        action={
          isAdmin(user) && (
            <Button onClick={() => setTask({ type: "add" })} className="flex items-center gap-2 pl-4">
              <Icon name="add" /> Add product
            </Button>
          )
        }
      >
        {isAdmin(user) ? "Prices reach every phone on its next sync." : "Stock is live. Only an admin can change prices."}
      </PageTitle>
      <QueryStatus query={products} />
      {products.data?.length === 0 && (
        <p className="rounded-[36px] bg-white p-7 text-muted">No products yet. Reps can only order what is on this list.</p>
      )}
      <ul className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {products.data?.map((product) => (
          <ProductCard key={product.id} product={product}>
            {isAdmin(user) && (
              <Button look="quiet" onClick={() => setTask({ type: "price", product })}>
                Price
              </Button>
            )}
            {movesOrders(user) && (
              <Button look="quiet" onClick={() => setTask({ type: "delivery", product })}>
                Add stock
              </Button>
            )}
          </ProductCard>
        ))}
      </ul>
      {task && <ProductDialog task={task} onClose={() => setTask(undefined)} />}
    </div>
  );
}

function ProductCard({ product, children }: { product: Product; children: React.ReactNode }) {
  const picture = pictures[product.category];
  return (
    <li className="rounded-[40px] bg-white p-3.5">
      <div className={`grid h-40 place-items-center rounded-[32px] ${picture.background}`}>
        <Image src={picture.src} alt="" width={140} height={140} className="h-36 w-auto" />
      </div>
      <div className="grid gap-3 p-3">
        <div className="flex justify-between gap-3">
          <div>
            <h2 className="text-lg font-semibold">{product.name}</h2>
            <p className="text-muted">{product.pack}</p>
          </div>
          <p className={`font-semibold ${product.stock < RUNNING_LOW ? "text-danger" : "text-on-mint"}`}>
            {stockLabel(product.stock)}
          </p>
        </div>
        <p className="text-2xl font-bold">{paise(product.pricePaise)}</p>
        <div className="flex flex-wrap gap-2">{children}</div>
      </div>
    </li>
  );
}

function stockLabel(stock: number) {
  if (stock === 0) return "Out of stock";
  return stock < RUNNING_LOW ? `${stock} left` : `${stock} in stock`;
}
