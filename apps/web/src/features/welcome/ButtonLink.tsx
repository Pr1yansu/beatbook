import Link from "next/link";

const looks = {
  blue: "bg-primary text-white hover:bg-primary-dark",
  white: "bg-white text-primary hover:bg-surface",
};

type Props = { href: string; look?: keyof typeof looks; large?: boolean; children: React.ReactNode };

/** Looks like a button and leads somewhere. Nothing is loaded ahead, or every visitor would wake up the free server. */
export function ButtonLink({ href, look = "blue", large = false, children }: Props) {
  return (
    <Link
      href={href}
      prefetch={false}
      className={`inline-grid place-items-center rounded-full font-semibold transition active:scale-[.97] ${looks[look]} ${
        large ? "min-h-14 px-7 text-lg" : "min-h-12 px-6"
      }`}
    >
      {children}
    </Link>
  );
}
