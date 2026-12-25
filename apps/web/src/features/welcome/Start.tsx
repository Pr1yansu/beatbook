import Image from "next/image";
import { ButtonLink } from "./ButtonLink";

const steps = [
  { title: "Register", text: "Your company, your mobile number and a PIN. It takes a minute." },
  { title: "Get approved", text: "A person looks at each new company. Your page changes when they decide." },
  { title: "Add your team", text: "Reps, managers and the office each get their own pages." },
];

export function Start() {
  return (
    <section className="grid gap-4 pt-10 lg:grid-cols-2 lg:gap-6">
      <div className="flex flex-col justify-between gap-10 rounded-[44px] bg-white p-7 sm:p-12">
        <div>
          <h2 className="text-4xl font-bold tracking-tight text-balance sm:text-5xl">A workspace for your company alone</h2>
          <p className="mt-5 max-w-md text-lg text-muted">
            Your shops, prices and orders stay yours. The database checks every row, so no company can read another&apos;s.
          </p>
        </div>
        <Image src="/art/shield.png" alt="" width={1000} height={1000} sizes="16rem" className="mx-auto h-auto w-56" />
      </div>
      <div className="flex flex-col gap-10 rounded-[44px] bg-white p-7 sm:p-12">
        <ol className="grid gap-9">
          {steps.map(({ title, text }, index) => (
            <li key={title} className="grid grid-cols-[auto_minmax(0,1fr)] gap-x-6">
              <span aria-hidden className="grid size-14 place-items-center rounded-full bg-selected text-2xl font-bold text-on-sky">
                {index + 1}
              </span>
              <div>
                <h3 className="text-2xl font-bold">{title}</h3>
                <p className="mt-1 text-lg text-muted">{text}</p>
              </div>
            </li>
          ))}
        </ol>
        <div className="mt-auto flex flex-wrap gap-3">
          <ButtonLink href="/register" large>
            Register your company
          </ButtonLink>
        </div>
      </div>
    </section>
  );
}
