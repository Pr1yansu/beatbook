import { Icon } from "./Icon";

export function Logo() {
  return (
    <span className="flex items-center gap-3 text-[23px] font-bold">
      <span className="grid size-10 place-items-center rounded-[14px] bg-primary text-white">
        <Icon name="map" />
      </span>
      Beatbook
    </span>
  );
}
