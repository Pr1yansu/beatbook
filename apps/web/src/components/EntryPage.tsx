import Image from "next/image";
import Link from "next/link";
import { Logo } from "./Logo";

type Props = { title: string; intro: string; beside: React.ReactNode; children: React.ReactNode };

/** The frame of the pages for people who are not signed in. */
export function EntryPage({ title, intro, beside, children }: Props) {
  return (
    <main className="mx-auto grid min-h-dvh max-w-6xl content-center gap-4 p-4 lg:grid-cols-2">
      <section className="hidden flex-col justify-between gap-10 rounded-[44px] bg-sky p-10 text-on-sky lg:flex">
        {beside}
        <Image src="/art/city.png" alt="" width={1000} height={418} priority className="h-auto w-full" />
      </section>
      <section className="rounded-[44px] bg-white p-7 sm:p-12">
        <Link href="/" className="inline-block rounded-2xl">
          <Logo />
        </Link>
        <h1 className="mt-10 text-3xl font-bold wrap-anywhere">{title}</h1>
        <p className="mt-2 mb-8 text-muted">{intro}</p>
        {children}
      </section>
    </main>
  );
}
