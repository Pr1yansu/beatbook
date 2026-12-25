import Image from "next/image";

// From the recorded run that the demo's Chaos lab shows. See R__demo_chaos_run.sql.
const results = [
  { value: "10,000", name: "orders sent by 500 phones" },
  { value: "3", name: "times the server was killed" },
  { value: "0", name: "orders lost or doubled" },
];

export function Proof() {
  return (
    <section className="grid items-center gap-x-10 overflow-hidden rounded-[44px] bg-on-sky p-7 text-white sm:p-12 lg:grid-cols-[minmax(0,7fr)_minmax(0,5fr)]">
      <div>
        <h2 className="text-4xl font-bold tracking-tight text-balance sm:text-5xl">Tested on a terrible network, on purpose</h2>
        <p className="mt-5 max-w-xl text-lg text-sky">
          The Chaos lab drops messages, repeats them and delivers them late. Then it counts what arrived. The admin of the
          demo can look at the whole run.
        </p>
        <dl className="mt-10 grid gap-6 sm:grid-cols-3">
          {results.map(({ value, name }) => (
            <div key={name} className="flex flex-col-reverse justify-end">
              <dt className="mt-1 text-sky">{name}</dt>
              <dd className="text-5xl font-bold xl:text-6xl">{value}</dd>
            </div>
          ))}
        </dl>
      </div>
      <Image src="/art/lab.png" alt="" width={1000} height={1000} sizes="(min-width: 1024px) 36vw, 80vw" className="mx-auto h-auto w-full max-w-md" />
    </section>
  );
}
