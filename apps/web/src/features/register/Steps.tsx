const steps = [
  ["Register", "Your company, your name, your number and a PIN."],
  ["We check it", "The owner of Beatbook gets a mail and approves your company."],
  ["Sign in", "Add your team, your products and your shops."],
];

/** What happens after the form, so nobody expects to be let in at once. */
export function Steps({ current }: { current: 1 | 2 | 3 }) {
  return (
    <ol className="grid gap-7">
      {steps.map(([title, text], index) => (
        <li key={title} aria-current={index + 1 === current ? "step" : undefined} className="group flex gap-5">
          <span
            aria-hidden
            className="grid size-11 shrink-0 place-items-center rounded-full bg-white text-lg font-bold group-aria-[current]:bg-primary group-aria-[current]:text-white"
          >
            {index + 1}
          </span>
          <span>
            <span className="block text-2xl font-bold">{title}</span>
            <span className="mt-1 block text-lg">{text}</span>
          </span>
        </li>
      ))}
    </ol>
  );
}
