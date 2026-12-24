create table customer (
    id            uuid primary key,
    org_id        uuid        not null references organization,
    name          text        not null,
    owner_name    text,
    phone         text,
    address       text,
    area          text,
    version       bigint      not null default 0,
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now()
);

create index customer_org_name on customer (org_id, name);

alter table customer enable row level security;
create policy own_org on customer using (org_id = current_org());

grant select, insert, update on customer to beatbook_app;
