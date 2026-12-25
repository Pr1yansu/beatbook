import Image from "next/image";
import Link from "next/link";
import { Icon, type IconName } from "@/components/Icon";

const steps: { href: string; icon: IconName; title: string; text: string; look: string }[] = [
  {
    href: "/people",
    icon: "customers",
    title: "Add your team",
    text: "Reps visit shops, managers plan their routes, the office handles orders.",
    look: "bg-mint text-on-mint",
  },
  {
    href: "/products",
    icon: "products",
    title: "Add your products",
    text: "Reps can only order what is on this list.",
    look: "bg-butter text-on-butter",
  },
  {
    href: "/customers",
    icon: "pin",
    title: "Add your shops",
    text: "A manager puts them on the routes.",
    look: "bg-violet text-on-violet",
  },
];

/** What the admin of a new company sees until there is a rep to report on. */
export function FirstSteps() {
  return (
    <div className="grid gap-4">
      <section className="overflow-hidden rounded-[40px] bg-sky px-8 pt-8 text-on-sky">
        <h1 className="text-3xl font-bold sm:text-4xl">Your company is ready</h1>
        <p className="mt-1.5">Once your first rep is added, this page shows their day.</p>
        <Image src="/art/city.png" alt="" width={1000} height={418} priority className="mx-auto mt-4 h-auto w-full max-w-2xl" />
      </section>
      <ul className="grid gap-4 md:grid-cols-3">
        {steps.map(({ href, icon, title, text, look }) => (
          <li key={href}>
            <Link href={href} className="flex h-full flex-col gap-5 rounded-[36px] bg-white p-6 transition-colors hover:bg-quiet">
              <span className={`grid size-12 place-items-center rounded-full ${look}`}>
                <Icon name={icon} />
              </span>
              <span>
                <span className="block text-xl font-bold">{title}</span>
                <span className="mt-1 block text-muted">{text}</span>
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </div>
  );
}
