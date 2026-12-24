-- Reserved the moment an order is saved. The check is the last line of defence against overselling.
alter table product add column stock integer not null default 0 check (stock >= 0);

alter table sales_order add column status text not null default 'NEW'
    check (status in ('NEW', 'CONFIRMED', 'PACKED'));

create index sales_order_latest on sales_order (org_id, placed_at desc);

-- What was ordered stays locked. Only its progress may change.
grant update (status) on sales_order to beatbook_app;
