-- Lets other tables point at a person and prove both belong to the same organisation.
alter table app_user add constraint app_user_org_id unique (org_id, id);

create table lead (
    id               uuid primary key,
    org_id           uuid        not null references organization,
    name             text        not null,
    phone            text,
    value_rupees     bigint      not null check (value_rupees >= 0),
    note             text,
    stage            text        not null check (stage in ('NEW', 'CONTACTED', 'QUOTED', 'WON', 'LOST')),
    stage_changed_at timestamptz not null,
    owner_id         uuid        not null,
    version          bigint      not null default 0,
    created_at       timestamptz not null,
    foreign key (org_id, owner_id) references app_user (org_id, id),
    unique (org_id, id)
);

create index lead_board on lead (org_id, stage, stage_changed_at desc);
create index lead_owner on lead (org_id, owner_id);

create table lead_stage_change (
    id         uuid primary key,
    org_id     uuid        not null references organization,
    lead_id    uuid        not null,
    from_stage text,
    to_stage   text        not null,
    changed_by uuid        not null,
    changed_at timestamptz not null,
    foreign key (org_id, lead_id) references lead (org_id, id),
    foreign key (org_id, changed_by) references app_user (org_id, id)
);

create index lead_stage_change_lead on lead_stage_change (org_id, lead_id, changed_at);

alter table lead enable row level security;
alter table lead_stage_change enable row level security;
create policy own_org on lead using (org_id = current_org());
create policy own_org on lead_stage_change using (org_id = current_org());

grant select, insert, update on lead to beatbook_app;
-- History is only ever added to.
grant select, insert on lead_stage_change to beatbook_app;
