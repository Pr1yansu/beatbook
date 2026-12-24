create table product (
    id          uuid primary key,
    org_id      uuid        not null references organization,
    name        text        not null,
    pack        text        not null,
    category    text        not null,
    -- Money in orders is kept in paise, so totals never lose a fraction.
    price_paise bigint      not null check (price_paise > 0),
    active      boolean     not null default true,
    unique (org_id, id)
);

create index product_org_name on product (org_id, name, pack);

alter table product enable row level security;
create policy own_org on product using (org_id = current_org());

grant select, insert, update on product to beatbook_app;
