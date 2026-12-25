type Bar = { label: string; value: number; tooltip: string };

type Props = {
  /** Read out in place of the drawing. */
  summary: string;
  bars: Bar[];
  format: (value: number) => string;
  /** How many labels fit under the chart on a wide screen. A phone shows every other one. */
  labels?: number;
};

/** One series of bars. Hovering or tabbing onto a bar shows its exact value. */
export function BarChart({ summary, bars, format, labels = 6 }: Props) {
  const top = niceCeiling(Math.max(...bars.map((bar) => bar.value), 1));
  const every = Math.ceil(bars.length / labels);
  const isEmpty = bars.every((bar) => bar.value === 0);

  return (
    <figure aria-label={summary} className="grid grid-cols-[auto_minmax(0,1fr)] gap-x-3 text-sm text-muted">
      <div aria-hidden className="flex h-56 flex-col justify-between text-right">
        <span className="-translate-y-1/2">{!isEmpty && format(top)}</span>
        <span>{!isEmpty && format(top / 2)}</span>
        <span className="translate-y-1/2">0</span>
      </div>
      <div className="relative h-56">
        {[0, 50, 100].map((height) => (
          <div key={height} className="absolute inset-x-0 h-px bg-quiet" style={{ bottom: `${height}%` }} />
        ))}
        <ul className="relative flex h-full items-end gap-0.5">
          {bars.map((bar) => (
            <li
              key={bar.label}
              tabIndex={0}
              aria-label={bar.tooltip}
              className="group relative flex h-full flex-1 items-end justify-center first:[&>span]:left-0 first:[&>span]:translate-x-0 last:[&>span]:right-0 last:[&>span]:left-auto last:[&>span]:translate-x-0"
            >
              <div
                className="w-full max-w-9 rounded-t bg-primary group-hover:bg-primary-dark"
                style={{ height: `${(bar.value / top) * 100}%` }}
              />
              <span
                aria-hidden
                className="pointer-events-none absolute top-0 left-1/2 z-10 hidden -translate-x-1/2 rounded-xl bg-ink px-3 py-1.5 whitespace-nowrap text-white group-hover:block group-focus:block"
              >
                {bar.tooltip}
              </span>
            </li>
          ))}
        </ul>
      </div>
      <div aria-hidden className="col-start-2 mt-3 flex gap-0.5">
        {bars.map((bar, index) => (
          <span key={bar.label} className="flex-1 overflow-visible text-center whitespace-nowrap">
            {index % every === 0 && (
              <span className={`-mx-10 ${index % (2 * every) === 0 ? "" : "hidden sm:inline"}`}>{bar.label}</span>
            )}
          </span>
        ))}
      </div>
    </figure>
  );
}

/** 1, 2 or 5 followed by zeros, so the axis reads easily. */
function niceCeiling(value: number) {
  const size = 10 ** Math.floor(Math.log10(value));
  return ([1, 2, 5].find((step) => step * size >= value) ?? 10) * size;
}
