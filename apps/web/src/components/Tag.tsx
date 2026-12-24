const looks = {
  sky: "bg-sky text-on-sky",
  mint: "bg-mint text-on-mint",
  violet: "bg-violet text-on-violet",
  butter: "bg-butter text-on-butter",
  peach: "bg-peach text-on-peach",
  quiet: "bg-quiet text-ink",
};

export type TagLook = keyof typeof looks;

export function Tag({ look, children }: { look: TagLook; children: React.ReactNode }) {
  return (
    <span className={`inline-block justify-self-start rounded-full px-3.5 py-1 text-sm font-semibold whitespace-nowrap ${looks[look]}`}>
      {children}
    </span>
  );
}
