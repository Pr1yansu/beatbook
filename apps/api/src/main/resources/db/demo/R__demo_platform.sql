-- Two more companies at work, and Nisha, who runs Beatbook and sees how all of them are doing.
-- Runs after the other demo data. Every id comes from what the row stands for, so it can run again safely.

insert into organization (id, name) values
    ('90000000-0000-0000-0000-000000000001', 'Beatbook'),
    ('d0000000-0000-0000-0000-000000000001', 'Konkan Foods')
on conflict do nothing;

update organization set created_at = now() - joined.days * interval '1 day'
from (values
    ('90000000-0000-0000-0000-000000000001'::uuid, 430),
    ('a0000000-0000-0000-0000-000000000001', 402),
    ('b0000000-0000-0000-0000-000000000001', 131),
    ('d0000000-0000-0000-0000-000000000001', 24)
) as joined (id, days)
where organization.id = joined.id;

insert into app_user (id, org_id, name, phone, role, area, pin_hash)
select gen_random_uuid(), org_id::uuid, name, phone, role, area, crypt('1234', gen_salt('bf', 10))
from (values
    ('90000000-0000-0000-0000-000000000001', 'Nisha Kamat',   '9822077700', 'ADMIN', null),
    ('b0000000-0000-0000-0000-000000000001', 'Sunil Wagh',    '9822066640', 'REP',   'Nashik Road'),
    ('b0000000-0000-0000-0000-000000000001', 'Pooja Bhamre',  '9822066641', 'REP',   'Panchavati'),
    ('d0000000-0000-0000-0000-000000000001', 'Rohit Naik',    '9822088800', 'ADMIN', null),
    ('d0000000-0000-0000-0000-000000000001', 'Tejas Sawant',  '9822088840', 'REP',   'Ratnagiri')
) as people (org_id, name, phone, role, area)
on conflict do nothing;

insert into platform_owner (phone, added) values ('9822077700', 'DEMO') on conflict do nothing;

insert into product (id, org_id, name, pack, category, price_paise) values
    ('e0000000-0000-0000-0000-000000000011', 'b0000000-0000-0000-0000-000000000001', 'Chana dal', '1 kg', 'PULSES', 11200),
    ('e0000000-0000-0000-0000-000000000021', 'd0000000-0000-0000-0000-000000000001', 'Coconut oil', '1 L', 'OIL', 24500)
on conflict do nothing;

-- One product each is enough here. The platform page shows totals.
create temporary table demo_beat on commit drop as
select md5('beat' || s.rep_phone || s.name)::uuid as id, u.org_id, u.id as rep_id, u.area, s.name, p.id as product_id,
       p.name || ' ' || p.pack as product_name, p.price_paise, least(60, joined.days) as days, s.often
from (values
    ('9822066640', 'Deolali Kirana',        '000000000007', 24),
    ('9822066640', 'Jail Road Provision',   '000000000011', 30),
    ('9822066640', 'Upnagar Super Shoppe',  '000000000007', 18),
    ('9822066641', 'Ramkund General',       '000000000011', 26),
    ('9822066641', 'Makhmalabad Traders',   '000000000007', 22),
    ('9822088840', 'Mandovi Stores',        '000000000021', 34),
    ('9822088840', 'Lighthouse Daily Needs','000000000021', 28)
) as s (rep_phone, name, product, often)
join app_user u on u.phone = s.rep_phone
join product p on p.id = ('e0000000-0000-0000-0000-' || s.product)::uuid
join lateral (select extract(day from now() - created_at)::int as days from organization where id = u.org_id) as joined on true;

insert into customer (id, org_id, name, area) select id, org_id, name, area from demo_beat
on conflict do nothing;

create temporary table demo_stop on commit drop as
select md5('stop' || shop.id || '/' || day)::uuid as id, shop.id as shop_id, shop.org_id, shop.rep_id,
       shop.product_id, shop.product_name, shop.price_paise, 6 + luck % 22 as quantity, luck,
       (date_trunc('day', now() at time zone 'Asia/Kolkata') - day * interval '1 day'
        + interval '10 hours' + luck * 4 * interval '1 minute') at time zone 'Asia/Kolkata' as at
from demo_beat shop
cross join lateral generate_series(1, shop.days) as day
cross join lateral (select ('x' || substr(md5(shop.name || '/' || day), 1, 6))::bit(24)::int % 100 as luck) as dice
where luck < shop.often and extract(isodow from now() at time zone 'Asia/Kolkata' - day * interval '1 day') < 7;

insert into visit (id, org_id, customer_id, rep_id, checked_in_at, received_at, outcome)
select id, org_id, shop_id, rep_id, at, at, case when luck % 4 = 0 then 'CLOSED' else 'ORDERED' end
from demo_stop
on conflict do nothing;

insert into sales_order (id, org_id, customer_id, rep_id, visit_id, placed_at, received_at, total_paise, status)
select md5('order' || id)::uuid, org_id, shop_id, rep_id, id, at, at, price_paise * quantity, 'PACKED'
from demo_stop where luck % 4 > 0
on conflict do nothing;

insert into order_line (id, org_id, order_id, position, product_id, product_name, price_paise, quantity)
select md5('line' || id)::uuid, org_id, md5('order' || id)::uuid, 1, product_id, product_name, price_paise, quantity
from demo_stop where luck % 4 > 0
on conflict do nothing;

insert into phone_sync (org_id, rep_id, synced_at)
select org_id, id, now() - interval '2 hours' from app_user where phone in ('9822066640', '9822066641', '9822088840')
on conflict do nothing;

-- What the phones sent to make all of these visits and orders. One in ninety came with something we could not accept.
insert into sync_operation (org_id, id, rep_id, type, status, received_at)
select org_id, md5('sent' || id)::uuid, rep_id, type,
       case when ('x' || substr(md5(id::text), 1, 6))::bit(24)::int % 90 = 0 then 'REFUSED' else 'APPLIED' end, at
from (
    select org_id, id, rep_id, 'SAVE_VISIT' as type, received_at as at from visit
    union all
    select org_id, id, rep_id, 'PLACE_ORDER', received_at from sales_order
) as sent
where org_id in ('a0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000001', 'd0000000-0000-0000-0000-000000000001')
on conflict do nothing;
