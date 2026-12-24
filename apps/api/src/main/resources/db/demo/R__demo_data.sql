-- Two distributors, so you can see that neither one sees the other.
-- Every PIN is 1234. Loaded only with the "local" profile.
create extension if not exists pgcrypto;

insert into organization (id, name) values
    ('a0000000-0000-0000-0000-000000000001', 'Pune West Distributors'),
    ('b0000000-0000-0000-0000-000000000001', 'Nashik Traders')
on conflict do nothing;

insert into app_user (id, org_id, name, phone, role, area, pin_hash)
select gen_random_uuid(), org_id::uuid, name, phone, role, area, crypt('1234', gen_salt('bf', 10))
from (values
    ('a0000000-0000-0000-0000-000000000001', 'Arjun Mehta', '9822055500', 'ADMIN',   null),
    ('a0000000-0000-0000-0000-000000000001', 'Meera Joshi', '9822055510', 'MANAGER', 'Pune West'),
    ('a0000000-0000-0000-0000-000000000001', 'Vikram Rao',  '9822055520', 'OFFICE',  null),
    ('a0000000-0000-0000-0000-000000000001', 'Ravi Patil',  '9822055540', 'REP',     'Kothrud'),
    ('b0000000-0000-0000-0000-000000000001', 'Farah Khan',  '9822066600', 'ADMIN',   null)
) as people (org_id, name, phone, role, area)
on conflict do nothing;

insert into customer (id, org_id, name, owner_name, phone, address, area) values
    ('c0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000001', 'Sharma Kirana Store', 'Anil Sharma', '9822055501', 'Karve Road', 'Kothrud'),
    ('c0000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000001', 'Laxmi Super Shoppe', null, null, 'Paud Road', 'Kothrud'),
    ('c0000000-0000-0000-0000-000000000003', 'a0000000-0000-0000-0000-000000000001', 'Om Sai Traders', null, null, 'Mayur Colony', 'Kothrud'),
    ('c0000000-0000-0000-0000-000000000004', 'b0000000-0000-0000-0000-000000000001', 'Godavari Stores', null, null, 'College Road', 'Nashik')
on conflict do nothing;

insert into app_user (id, org_id, name, phone, role, area, pin_hash)
select gen_random_uuid(), 'a0000000-0000-0000-0000-000000000001', name, phone, 'REP', area, crypt('1234', gen_salt('bf', 10))
from (values
    ('Sneha Deshmukh', '9822055541', 'Hadapsar'),
    ('Asha Kulkarni',  '9822055542', 'Baner'),
    ('Imran Shaikh',   '9822055543', 'Camp'),
    ('Kiran Jadhav',   '9822055544', 'Wakad')
) as reps (name, phone, area)
on conflict do nothing;

insert into lead (id, org_id, name, value_rupees, note, stage, stage_changed_at, created_at, owner_id)
select ('d0000000-0000-0000-0000-0000000000' || n)::uuid, u.org_id, l.name, value, note, stage,
       now() - days * interval '1 day', now() - (days + 5) * interval '1 day', u.id
from (values
    ('01', 'Green Basket',       9000, 'Met at Karve Road market',   'NEW',       0, '9822055540'),
    ('02', 'Camp Corner Store', 18000, null,                         'NEW',       1, '9822055543'),
    ('03', 'Hotel Swad',        18500, 'Call back on Thursday',      'CONTACTED', 1, '9822055540'),
    ('04', 'Patil Bakery',      14000, 'Asked about flour bags',     'CONTACTED', 2, '9822055540'),
    ('05', 'Baner Bites',       22000, null,                         'CONTACTED', 4, '9822055542'),
    ('06', 'Shree Mart',        32000, 'Wants a price list',         'QUOTED',    3, '9822055540'),
    ('07', 'Wakad Wholesale',   33000, null,                         'QUOTED',    0, '9822055544'),
    ('08', 'Magarpatta Mart',   24700, null,                         'WON',       5, '9822055541'),
    ('09', 'Aundh Grocers',     16500, null,                         'WON',      14, '9822055542')
) as l (n, name, value, note, stage, days, rep_phone)
join app_user u on u.phone = l.rep_phone
on conflict do nothing;

-- One history row for each demo lead, reusing the lead's id so this can run again safely.
insert into lead_stage_change (id, org_id, lead_id, from_stage, to_stage, changed_by, changed_at)
select id, org_id, id, null, 'NEW', owner_id, created_at from lead where id::text like 'd0000000-%'
on conflict do nothing;

insert into customer (id, org_id, name, owner_name, phone, address, area) values
    ('c0000000-0000-0000-0000-000000000005', 'a0000000-0000-0000-0000-000000000001', 'Balaji Departmental', 'Suresh Pawar', '9822055505', 'Dahanukar Colony', 'Kothrud'),
    ('c0000000-0000-0000-0000-000000000006', 'a0000000-0000-0000-0000-000000000001', 'Ganesh General Stores', 'Ganesh More', '9822055506', 'Ideal Colony', 'Kothrud'),
    ('c0000000-0000-0000-0000-000000000007', 'a0000000-0000-0000-0000-000000000001', 'Kothrud Provision', 'Rekha Shinde', '9822055507', 'Bhusari Colony', 'Kothrud')
on conflict do nothing;

insert into product (id, org_id, name, pack, category, price_paise) values
    ('e0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000001', 'Sunflower oil', '1 L', 'OIL', 14200),
    ('e0000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000001', 'Sunflower oil', '5 L', 'OIL', 69000),
    ('e0000000-0000-0000-0000-000000000003', 'a0000000-0000-0000-0000-000000000001', 'Toor dal', '1 kg', 'PULSES', 16800),
    ('e0000000-0000-0000-0000-000000000004', 'a0000000-0000-0000-0000-000000000001', 'Toor dal', '500 g', 'PULSES', 8800),
    ('e0000000-0000-0000-0000-000000000005', 'a0000000-0000-0000-0000-000000000001', 'Detergent bar', '250 g', 'SOAP', 2200),
    ('e0000000-0000-0000-0000-000000000006', 'a0000000-0000-0000-0000-000000000001', 'Bath soap', '100 g, pack of 4', 'SOAP', 9600),
    ('e0000000-0000-0000-0000-000000000007', 'b0000000-0000-0000-0000-000000000001', 'Groundnut oil', '1 L', 'OIL', 21000)
on conflict do nothing;

-- Ravi has the same six shops every day, so the demo works whenever it is opened.
insert into route_stop (id, org_id, rep_id, customer_id, weekday, position)
select gen_random_uuid(), u.org_id, u.id, ('c0000000-0000-0000-0000-00000000000' || shop)::uuid, weekday, position
from app_user u
cross join generate_series(1, 7) as weekday
cross join unnest(array[1, 2, 3, 5, 6, 7]) with ordinality as stops (shop, position)
where u.phone = '9822055540'
on conflict do nothing;

insert into visit (id, org_id, customer_id, rep_id, checked_in_at, received_at, outcome, note)
select 'f0000000-0000-0000-0000-000000000001', org_id, 'c0000000-0000-0000-0000-000000000001', id,
       now() - interval '12 days', now() - interval '12 days', 'ORDERED', 'Asked for smaller dal packs'
from app_user where phone = '9822055540'
on conflict do nothing;

insert into sales_order (id, org_id, customer_id, rep_id, visit_id, placed_at, received_at, total_paise)
select 'f1000000-0000-0000-0000-000000000001', org_id, 'c0000000-0000-0000-0000-000000000001', id,
       'f0000000-0000-0000-0000-000000000001', now() - interval '12 days', now() - interval '12 days', 506400
from app_user where phone = '9822055540'
on conflict do nothing;

insert into order_line (id, org_id, order_id, position, product_id, product_name, price_paise, quantity) values
    ('f2000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000001', 'f1000000-0000-0000-0000-000000000001', 0, 'e0000000-0000-0000-0000-000000000001', 'Sunflower oil 1 L', 14200, 12),
    ('f2000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000001', 'f1000000-0000-0000-0000-000000000001', 1, 'e0000000-0000-0000-0000-000000000003', 'Toor dal 1 kg', 16800, 20)
on conflict do nothing;
