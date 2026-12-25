const PERIODS = [7, 30, 90];

/** How many days a report goes back. */
export function Periods({ days, onChange }: { days: number; onChange: (days: number) => void }) {
  return (
    <div role="group" aria-label="Period" className="flex gap-1 rounded-full bg-white p-1">
      {PERIODS.map((period) => (
        <button
          key={period}
          type="button"
          aria-pressed={period === days}
          onClick={() => onChange(period)}
          className={`min-h-11 rounded-full px-4 font-semibold ${period === days ? "bg-primary text-white" : "text-muted hover:bg-surface"}`}
        >
          {period} days
        </button>
      ))}
    </div>
  );
}
