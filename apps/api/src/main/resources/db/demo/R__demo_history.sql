-- Two months of ordinary work, so the dashboards have something to show.
-- Runs after R__demo_data.sql. Every id comes from what the row stands for, so it can run again safely.

update product set stock = levels.stock
from (values
    ('e0000000-0000-0000-0000-000000000001'::uuid, 640),
    ('e0000000-0000-0000-0000-000000000002', 180),
    ('e0000000-0000-0000-0000-000000000003', 420),
    ('e0000000-0000-0000-0000-000000000004', 9),
    ('e0000000-0000-0000-0000-000000000005', 900),
    ('e0000000-0000-0000-0000-000000000006', 260),
    ('e0000000-0000-0000-0000-000000000007', 100)
) as levels (id, stock)
where product.id = levels.id;

create temporary table demo_shop on commit drop as
select ('c0000000-0000-0000-0000-0000000000' || n)::uuid as id, u.org_id, u.id as rep_id, s.*
from (values
    ('01', '9822055540', 'Sharma Kirana Store',   'Anil Sharma',     'Karve Road',        18.5039, 73.8180),
    ('02', '9822055540', 'Laxmi Super Shoppe',    null,              'Paud Road',         18.5086, 73.8055),
    ('03', '9822055540', 'Om Sai Traders',        null,              'Mayur Colony',      18.5045, 73.8213),
    ('05', '9822055540', 'Balaji Departmental',   'Suresh Pawar',    'Dahanukar Colony',  18.4985, 73.8125),
    ('10', '9822055541', 'Magar General Stores',  'Prakash Magar',   'Magarpatta Road',   18.5136, 73.9278),
    ('11', '9822055541', 'Tulja Kirana',          'Sunita Tupe',     'Hadapsar Gaon',     18.5008, 73.9405),
    ('12', '9822055541', 'Amanora Daily Needs',   null,              'Amanora Park',      18.5187, 73.9347),
    ('13', '9822055541', 'Shivam Provision',      'Shivaji Hole',    'Sasane Nagar',      18.4945, 73.9330),
    ('14', '9822055542', 'Baner Fresh Mart',      'Neha Kalamkar',   'Baner Road',        18.5590, 73.7868),
    ('15', '9822055542', 'Pashan Stores',         null,              'Pashan Sus Road',   18.5414, 73.7925),
    ('16', '9822055542', 'Balewadi Bazaar',       'Rohan Balwadkar', 'Balewadi High St',  18.5700, 73.7740),
    ('17', '9822055543', 'Camp Provision House',  'Yusuf Shaikh',    'MG Road',           18.5158, 73.8790),
    ('18', '9822055543', 'New Bombay Stores',     null,              'East Street',       18.5128, 73.8806),
    ('19', '9822055543', 'Wanowrie Super Market', 'Firoz Irani',     'Salunke Vihar',     18.4872, 73.8980),
    ('20', '9822055544', 'Wakad Super Shoppe',    'Mahesh Kaspate',  'Datta Mandir Road', 18.5987, 73.7688),
    ('21', '9822055544', 'Hinjawadi Needs',       null,              'Phase 1',           18.5913, 73.7389),
    ('22', '9822055544', 'Sai Chowk Kirana',      'Datta Sakhare',   'Pimple Saudagar',   18.5975, 73.7980)
) as s (n, rep_phone, name, owner_name, address, latitude, longitude)
join app_user u on u.phone = s.rep_phone;

insert into customer (id, org_id, name, owner_name, phone, address, area)
select shop.id, shop.org_id, shop.name, shop.owner_name, '98220556' || shop.n, shop.address, rep.area
from demo_shop shop join app_user rep on rep.id = shop.rep_id
on conflict do nothing;

insert into route_stop (id, org_id, rep_id, customer_id, weekday, position)
select md5('stop' || shop.n || weekday)::uuid, shop.org_id, shop.rep_id, shop.id, weekday, shop.n::int
from demo_shop shop cross join generate_series(1, 7) as weekday
where shop.rep_phone <> '9822055540'
on conflict do nothing;

-- Each rep skips some shops on some days, and rests on Sundays. "luck" is random-looking but always the same.
-- Today's rows belong to the other reps only: Ravi's day is left for whoever tries the phone app.
create temporary table demo_visit on commit drop as
select md5('visit' || shop.n || '/' || day)::uuid as id, shop.id as shop_id, shop.org_id, shop.rep_id, shop.name,
       shop.latitude, shop.longitude, day, luck,
       case when day = 0
            then greatest(now() - (15 + luck * 2) * interval '1 minute',
                          date_trunc('day', now() at time zone 'Asia/Kolkata') at time zone 'Asia/Kolkata')
            else (date_trunc('day', now() at time zone 'Asia/Kolkata') - day * interval '1 day'
                  + interval '10 hours' + luck * 4 * interval '1 minute') at time zone 'Asia/Kolkata'
       end as at,
       case when luck < 62 then 'ORDERED' when luck < 80 then 'NO_NEED' else 'CLOSED' end as outcome
from demo_shop shop
cross join generate_series(0, 60) as day
cross join lateral (select ('x' || substr(md5(shop.n || '/' || day), 1, 6))::bit(24)::int % 100 as luck) as dice
where case when day = 0
           then shop.rep_phone <> '9822055540' and luck < 75
           else luck % 3 = 0 and extract(isodow from now() at time zone 'Asia/Kolkata' - day * interval '1 day') < 7
      end;

insert into visit (id, org_id, customer_id, rep_id, checked_in_at, received_at, outcome,
                   latitude, longitude, accuracy_metres)
select id, org_id, shop_id, rep_id, at, at, outcome, latitude, longitude, 10 + luck % 20
from demo_visit
on conflict do nothing;

-- Two or three products each.
create temporary table demo_line on commit drop as
select md5('line' || v.id || p.id)::uuid as id, v.id as visit_id, v.org_id, p.id as product_id,
       p.name || ' ' || p.pack as product_name, p.price_paise, p.position, 4 + (v.luck * p.position) % 20 as quantity
from demo_visit v
join (select product.*, right(id::text, 1)::int as position from product) p
  on p.org_id = v.org_id and (p.position + v.luck) % 5 < 2
where v.outcome = 'ORDERED';

insert into sales_order (id, org_id, customer_id, rep_id, visit_id, placed_at, received_at, total_paise, status)
select md5('order' || v.id)::uuid, v.org_id, v.shop_id, v.rep_id, v.id, v.at, v.at, sum(l.price_paise * l.quantity),
       case when v.day = 0 then 'NEW' when v.day = 1 then 'CONFIRMED' else 'PACKED' end
from demo_visit v join demo_line l on l.visit_id = v.id
group by v.id, v.org_id, v.shop_id, v.rep_id, v.at, v.day
on conflict do nothing;

insert into order_line (id, org_id, order_id, position, product_id, product_name, price_paise, quantity)
select id, org_id, md5('order' || visit_id)::uuid, position, product_id, product_name, price_paise, quantity
from demo_line
on conflict do nothing;

insert into phone_sync (org_id, rep_id, synced_at)
select org_id, id, now() - (right(phone, 1)::int * 9) * interval '1 minute'
from app_user where phone between '9822055541' and '9822055544'
on conflict do nothing;

-- Ravi was without signal when the office corrected this number.
insert into sync_conflict (id, org_id, record_type, record_id, field, rep_id, rep_value, created_at)
select 'f3000000-0000-0000-0000-000000000001', org_id, 'CUSTOMER', 'c0000000-0000-0000-0000-000000000005', 'phone', id,
       '9822055575', now() - interval '40 minutes'
from app_user where phone = '9822055540'
on conflict do nothing;

insert into whatsapp_account (org_id, phone_number_id, display_number) values
    ('a0000000-0000-0000-0000-000000000001', 'demo-number', '9822055500')
on conflict do nothing;

insert into message (id, org_id, customer_id, direction, body, status, provider_id, created_at) values
    ('f4000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000001', 'c0000000-0000-0000-0000-000000000001',
     'OUT', 'Sharma Kirana Store ji, your order for ₹5,064 is confirmed.', 'READ', 'demo-1', now() - interval '3 hours'),
    ('f4000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000001', 'c0000000-0000-0000-0000-000000000001',
     'IN', 'Ok. Can you also send 5 kg dal packs?', 'RECEIVED', 'demo-2', now() - interval '2 hours')
on conflict do nothing;
