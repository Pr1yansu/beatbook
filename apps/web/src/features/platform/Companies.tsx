import { Tag } from "@/components/Tag";
import { daysSince, monthAndYear, relativeDay, wholeRupees } from "@/lib/format";
import type { Company } from "./report";

/** After this many days without a visit, an order or a sync, somebody should call them. */
const QUIET_AFTER_DAYS = 3;

export function Companies({ companies }: { companies: Company[] }) {
  return (
    <section className="rounded-[36px] bg-white p-4">
      <h2 className="px-3 pt-3 pb-4 text-xl font-semibold">Companies</h2>
      <table className="w-full border-separate border-spacing-y-1 text-left">
        <thead className="text-sm text-muted">
          <tr>
            <th scope="col" className="px-4 py-2 font-medium">Company</th>
            <th scope="col" className="hidden px-4 py-2 text-right font-medium lg:table-cell">Shops</th>
            <th scope="col" className="hidden px-4 py-2 text-right font-medium md:table-cell">Reps at work</th>
            <th scope="col" className="hidden px-4 py-2 text-right font-medium sm:table-cell">Orders</th>
            <th scope="col" className="px-4 py-2 text-right font-medium">Sales</th>
            <th scope="col" className="hidden px-4 py-2 font-medium sm:table-cell">Last active</th>
          </tr>
        </thead>
        <tbody>
          {companies.map((company) => (
            <tr key={company.name} className="bg-row">
              <th scope="row" className="rounded-l-2xl px-4 py-3 font-semibold">
                {company.name}
                <span className="block text-sm font-normal text-muted">Since {monthAndYear(company.since)}</span>
                <span className="mt-2 block sm:hidden">
                  <LastActive at={company.lastSeen} />
                </span>
              </th>
              <td className="hidden px-4 py-3 text-right lg:table-cell">{company.shops}</td>
              <td className="hidden px-4 py-3 text-right md:table-cell">{company.working}</td>
              <td className="hidden px-4 py-3 text-right sm:table-cell">{company.orders}</td>
              <td className="rounded-r-2xl px-4 py-3 text-right font-bold sm:rounded-none">{wholeRupees(company.salesPaise)}</td>
              <td className="hidden rounded-r-2xl px-4 py-3 sm:table-cell">
                <LastActive at={company.lastSeen} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}

function LastActive({ at }: { at: string | null }) {
  if (!at) return <Tag look="quiet">Not started</Tag>;
  return <Tag look={daysSince(at) > QUIET_AFTER_DAYS ? "butter" : "mint"}>{relativeDay(at)}</Tag>;
}
