create table sales_order (
    id          uuid primary key,
    org_id      uuid        not null references organization,
    customer_id uuid        not null,
    rep_id      uuid        not null,
    visit_id    uuid,
    placed_at   timestamptz not null,
    received_at timestamptz not null,
    total_paise bigint      not null check (total_paise > 0),
    foreign key (org_id, customer_id) references customer (org_id, id),
    foreign key (org_id, rep_id) references app_user (org_id, id),
    foreign key (org_id, visit_id) references visit (org_id, id),
    unique (org_id, id)
);

create index sales_order_customer on sales_order (org_id, customer_id, placed_at desc);
create index sales_order_rep on sales_order (org_id, rep_id, placed_at desc);

-- Name and price are copied in, so changing a product later does not rewrite old orders.
create table order_line (
    id           uuid primary key,
    org_id       uuid     not null references organization,
    order_id     uuid     not null,
    position     smallint not null,
    product_id   uuid     not null,
    product_name text     not null,
    price_paise  bigint   not null check (price_paise > 0),
    quantity     integer  not null check (quantity > 0),
    foreign key (org_id, order_id) references sales_order (org_id, id),
    foreign key (org_id, product_id) references product (org_id, id),
    unique (order_id, product_id)
);

alter table sales_order enable row level security;
alter table order_line enable row level security;
create policy own_org on sales_order using (org_id = current_org());
create policy own_org on order_line using (org_id = current_org());

-- A sent order is locked.
grant select, insert on sales_order, order_line to beatbook_app;
