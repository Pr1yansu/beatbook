const looks = {
  info: "bg-mint text-on-mint",
  problem: "bg-peach text-on-peach",
};

type Props = { look?: keyof typeof looks; children: React.ReactNode; action?: { label: string; onClick: () => void } };

export function Notice({ look = "problem", children, action }: Props) {
  return (
    <div
      role={look === "problem" ? "alert" : "status"}
      className={`flex flex-wrap items-center justify-between gap-x-4 gap-y-2 rounded-3xl px-5 py-3.5 font-medium ${looks[look]}`}
    >
      <span>{children}</span>
      {action && (
        <button type="button" onClick={action.onClick} className="min-h-11 font-bold underline underline-offset-4">
          {action.label}
        </button>
      )}
    </div>
  );
}
