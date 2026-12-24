alter table customer add constraint customer_org_id unique (org_id, id);

-- The shops a rep calls on, in order, for each day of the week (1 is Monday).
create table route_stop (
    id          uuid primary key,
    org_id      uuid     not null references organization,
    rep_id      uuid     not null,
    customer_id uuid     not null,
    weekday     smallint not null check (weekday between 1 and 7),
    position    smallint not null,
    foreign key (org_id, rep_id) references app_user (org_id, id),
    foreign key (org_id, customer_id) references customer (org_id, id),
    unique (org_id, rep_id, weekday, customer_id)
);

-- The phone chooses the id, so sending the same visit twice cannot create two.
create table visit (
    id              uuid primary key,
    org_id          uuid        not null references organization,
    customer_id     uuid        not null,
    rep_id          uuid        not null,
    checked_in_at   timestamptz not null,
    received_at     timestamptz not null,
    outcome         text        not null check (outcome in ('ORDERED', 'CLOSED', 'NO_NEED')),
    note            text,
    latitude        double precision check (latitude between -90 and 90),
    longitude       double precision check (longitude between -180 and 180),
    accuracy_metres double precision check (accuracy_metres >= 0),
    foreign key (org_id, customer_id) references customer (org_id, id),
    foreign key (org_id, rep_id) references app_user (org_id, id),
    unique (org_id, id),
    check ((latitude is null) = (longitude is null))
);

create index visit_customer on visit (org_id, customer_id, checked_in_at desc);
create index visit_rep on visit (org_id, rep_id, checked_in_at desc);

alter table route_stop enable row level security;
alter table visit enable row level security;
create policy own_org on route_stop using (org_id = current_org());
create policy own_org on visit using (org_id = current_org());

grant select on route_stop to beatbook_app;
-- A visit is a record of what happened, so it is never edited.
grant select, insert on visit to beatbook_app;
