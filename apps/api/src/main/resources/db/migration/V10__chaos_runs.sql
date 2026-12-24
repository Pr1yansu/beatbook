-- Reports from the Chaos lab, which runs against a database of its own. They belong to no organisation.
create table chaos_run (
    id     uuid primary key default gen_random_uuid(),
    ran_at timestamptz not null,
    report jsonb       not null
);

grant select on chaos_run to beatbook_app;
