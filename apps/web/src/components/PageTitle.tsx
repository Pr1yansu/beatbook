type Props = { title: string; children?: React.ReactNode; action?: React.ReactNode };

/** The heading of a page, with one line under it and room for a button. */
export function PageTitle({ title, children, action }: Props) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 className="text-3xl font-bold sm:text-4xl">{title}</h1>
        {children && <p className="mt-1.5 text-muted">{children}</p>}
      </div>
      {action}
    </div>
  );
}
