import { useId } from "react";
import { Button } from "@/components/Button";
import { Dialog } from "@/components/Dialog";
import { Field, inputLook } from "@/components/Field";
import { Notice } from "@/components/Notice";
import { fieldErrors } from "@/lib/api";
import { categoryNames, toPaise, useChangeProduct, type Category, type Product, type ProductChange } from "./products";

export type Task = { type: "add" } | { type: "price"; product: Product } | { type: "delivery"; product: Product };

export function ProductDialog({ task, onClose }: { task: Task; onClose: () => void }) {
  const change = useChangeProduct();
  const errors = fieldErrors(change.error);

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    change.mutate(readForm(task, new FormData(event.currentTarget)), { onSuccess: onClose });
  }

  return (
    <Dialog title={titleOf(task)} onClose={onClose}>
      <form onSubmit={submit} className="grid gap-4">
        {task.type === "add" && (
          <>
            <Field label="Name" name="name" maxLength={100} required error={errors.name} />
            <Field label="Pack size" name="pack" placeholder="1 L" maxLength={50} required error={errors.pack} />
            <CategoryField />
          </>
        )}
        {task.type !== "delivery" && (
          <Field
            label="Price in rupees"
            name="price"
            type="number"
            min="0.01"
            step="0.01"
            defaultValue={task.type === "price" ? task.product.pricePaise / 100 : undefined}
            required
            error={errors.pricePaise}
          />
        )}
        {task.type !== "price" && (
          <Field
            label={task.type === "add" ? "In stock now" : "How many arrived"}
            name="quantity"
            type="number"
            min={task.type === "add" ? 0 : 1}
            required
            error={errors.stock ?? errors.quantity}
          />
        )}
        {change.error && Object.keys(errors).length === 0 && <Notice>{change.error.message}</Notice>}
        <Button type="submit" disabled={change.isPending} className="mt-2">
          {change.isPending ? "Saving…" : "Save"}
        </Button>
      </form>
    </Dialog>
  );
}

function CategoryField() {
  const id = useId();
  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block font-medium">
        Category
      </label>
      <select id={id} name="category" className={inputLook}>
        {Object.entries(categoryNames).map(([value, name]) => (
          <option key={value} value={value}>
            {name}
          </option>
        ))}
      </select>
    </div>
  );
}

function titleOf(task: Task) {
  if (task.type === "add") return "Add a product";
  const name = `${task.product.name} ${task.product.pack}`;
  return task.type === "price" ? `Price of ${name}` : `Stock for ${name}`;
}

function readForm(task: Task, form: FormData): ProductChange {
  switch (task.type) {
    case "add":
      return {
        type: "add",
        product: {
          name: String(form.get("name")),
          pack: String(form.get("pack")),
          category: form.get("category") as Category,
          pricePaise: toPaise(form.get("price")),
          stock: Number(form.get("quantity")),
        },
      };
    case "price":
      return { type: "price", id: task.product.id, pricePaise: toPaise(form.get("price")) };
    case "delivery":
      return { type: "delivery", id: task.product.id, quantity: Number(form.get("quantity")) };
  }
}
