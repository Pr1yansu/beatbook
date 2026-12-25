import { Icon } from "./Icon";

/** @param company whose workspace this is, when somebody is signed in */
export function Logo({ company }: { company?: string }) {
  return (
    <span className="flex min-w-0 items-center gap-3 text-[23px] leading-tight font-bold">
      <span className="grid size-10 shrink-0 place-items-center rounded-[14px] bg-primary text-white">
        <Icon name="map" />
      </span>
      <span className="min-w-0">
        Beatbook
        {company && <span className="line-clamp-2 text-[13px] leading-snug font-medium text-muted">{company}</span>}
      </span>
    </span>
  );
}
