const colours = [
  "bg-sky text-on-sky",
  "bg-mint text-on-mint",
  "bg-peach text-on-peach",
  "bg-butter text-on-butter",
  "bg-violet text-on-violet",
];

/** The same person always gets the same colour. */
export function Avatar({ name, small = false }: { name: string; small?: boolean }) {
  const initials = name.split(" ").map((word) => word[0]).slice(0, 2).join("").toUpperCase();
  const sum = [...name].reduce((total, letter) => total + letter.charCodeAt(0), 0);
  const size = small ? "size-7 text-xs" : "size-11 text-[15px]";

  return (
    <span
      aria-hidden
      className={`grid shrink-0 place-items-center rounded-full font-bold ${size} ${colours[sum % colours.length]}`}
    >
      {initials}
    </span>
  );
}
