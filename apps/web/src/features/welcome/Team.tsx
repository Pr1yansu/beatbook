import Image from "next/image";

/** The three people who use Beatbook, each with the page they see most. */
export function Team() {
  return (
    <section className="grid gap-4 lg:gap-6">
      <h2 className="px-4 pt-14 pb-4 text-4xl font-bold tracking-tight text-balance sm:text-5xl">
        On the road and in the office, everyone sees the same day
      </h2>
      <div className="grid gap-4 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] lg:grid-rows-2 lg:gap-6">
        <Card
          look="bg-violet text-on-violet lg:row-span-2"
          title="Reps take orders anywhere"
          text="Visits, orders and leads work without signal. The phone sends them once it is back online."
        >
          <Image
            src="/product/offline.webp"
            alt="An order that was taken in airplane mode, safe on the phone"
            width={1080}
            height={2400}
            sizes="(min-width: 1024px) 22rem, 70vw"
            className="mx-auto mt-10 -mb-40 w-[min(22rem,80%)] rounded-[44px] border-[7px] border-ink shadow-2xl shadow-on-violet/25"
          />
        </Card>
        <Card
          look="bg-mint text-on-mint"
          title="Managers move leads forward"
          text="From the first hello to a won shop, with who is on it and what it is worth."
        >
          <Shot src="/product/leads.webp" alt="Leads by stage, from new to won" />
        </Card>
        <Card
          look="bg-butter text-on-butter"
          title="The office packs every order"
          text="New orders ring a bell. Stock counts down by itself, and shops hear back on WhatsApp."
        >
          <Shot src="/product/orders.webp" alt="Orders to confirm and to pack" />
        </Card>
      </div>
    </section>
  );
}

type Props = { look: string; title: string; text: string; children: React.ReactNode };

function Card({ look, title, text, children }: Props) {
  return (
    <article className={`flex flex-col overflow-hidden rounded-[44px] p-7 pb-0 sm:p-10 sm:pb-0 ${look}`}>
      <h3 className="text-3xl font-bold">{title}</h3>
      <p className="mt-2 max-w-md text-lg">{text}</p>
      {children}
    </article>
  );
}

function Shot({ src, alt }: { src: string; alt: string }) {
  return (
    <Image
      src={src}
      alt={alt}
      width={2080}
      height={1000}
      sizes="(min-width: 1024px) 55vw, 95vw"
      className="mt-8 -mr-7 h-56 w-[calc(100%+1.75rem)] max-w-none rounded-tl-[24px] object-cover object-left-top shadow-xl shadow-ink/10 sm:-mr-10 sm:h-64 sm:w-[calc(100%+2.5rem)]"
    />
  );
}
