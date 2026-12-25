-- Two months of ordinary work, so the dashboards have something to show.
-- Runs after R__demo_data.sql. Every id comes from what the row stands for, so it can run again safely.

update product set stock = levels.stock
from (values
    ('e0000000-0000-0000-0000-000000000001'::uuid, 640),
    ('e0000000-0000-0000-0000-000000000002', 180),
    ('e0000000-0000-0000-0000-000000000003', 420),
    ('e0000000-0000-0000-0000-000000000004', 9),
    ('e0000000-0000-0000-0000-000000000005', 900),
    ('e0000000-0000-0000-0000-000000000006', 260)
) as levels (id, stock)
where product.id = levels.id;

-- Whose shops these are and where, because refresh_demo() below needs both. The application can't read it.
create table if not exists demo_shop (
    id        uuid primary key,
    rep_phone text             not null,
    latitude  double precision not null,
    longitude double precision not null
);

create temporary table shop on commit drop as
select ('c0000000-0000-0000-0000-0000000000' || n)::uuid as id, s.*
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
) as s (n, rep_phone, name, owner_name, address, latitude, longitude);

insert into demo_shop (id, rep_phone, latitude, longitude)
select id, rep_phone, latitude, longitude from shop
on conflict do nothing;

insert into customer (id, org_id, name, owner_name, phone, address, area)
select shop.id, rep.org_id, shop.name, shop.owner_name, '98220556' || shop.n, shop.address, rep.area
from shop join app_user rep on rep.phone = shop.rep_phone
on conflict do nothing;

insert into route_stop (id, org_id, rep_id, customer_id, weekday, position)
select md5('stop' || shop.n || weekday)::uuid, rep.org_id, rep.id, shop.id, weekday, shop.n::int
from shop join app_user rep on rep.phone = shop.rep_phone cross join generate_series(1, 7) as weekday
where shop.rep_phone <> '9822055540'
on conflict do nothing;

-- Adds the days that have passed since somebody last looked, so the demo never looks abandoned. It runs whenever
-- somebody signs in to the demo, and only fills days on which a rep did nothing. What visitors entered stays.
create or replace function refresh_demo()
    returns void
    language sql volatile security definer
    set search_path = public, pg_temp
as $$
    -- Each rep skips some shops on some days, and rests on Sundays. "luck" is random-looking but always the same.
    -- Today's rows belong to the other reps only: Ravi's day is left for whoever tries the phone app.
    with calendar as (
        select day::date as day, day::date = (now() at time zone 'Asia/Kolkata')::date as today,
               day::date::timestamp at time zone 'Asia/Kolkata' as midnight
        from generate_series((now() at time zone 'Asia/Kolkata')::date - 60, (now() at time zone 'Asia/Kolkata')::date,
                             interval '1 day') as day
    ), stop as (
        select md5('visit' || shop.id || day)::uuid as id, shop.id as shop_id, rep.org_id, rep.id as rep_id,
               shop.latitude, shop.longitude, luck,
               case when today then greatest(now() - (15 + luck * 2) * interval '1 minute', midnight)
                    else midnight + interval '10 hours' + luck * 6 * interval '1 minute' end as at,
               case when luck % 10 < 7 then 'ORDERED' when luck % 10 < 9 then 'NO_NEED' else 'CLOSED' end as outcome
        from calendar
        cross join demo_shop shop
        join app_user rep on rep.phone = shop.rep_phone
        cross join lateral (
            select ('x' || substr(md5(shop.id || '/' || day), 1, 6))::bit(24)::int % 100 as luck
        ) as dice
        where case when today then rep.phone <> '9822055540' and luck < 75
                   else luck < 55 and extract(isodow from day) < 7 end
          and not exists (
              select from visit v where v.org_id = rep.org_id and v.rep_id = rep.id
                  and v.checked_in_at >= midnight and v.checked_in_at < midnight + interval '1 day')
    ), visited as (
        insert into visit (id, org_id, customer_id, rep_id, checked_in_at, received_at, outcome,
                           latitude, longitude, accuracy_metres)
        select id, org_id, shop_id, rep_id, at, at, outcome, latitude, longitude, 10 + luck % 20 from stop
        on conflict do nothing
        returning id
    ), line as (
        -- Two or three products each.
        select md5('line' || stop.id || product.id)::uuid as id, stop.id as visit_id, stop.org_id, stop.shop_id,
               stop.rep_id, stop.at, product.id as product_id, product.name || ' ' || product.pack as product_name,
               product.price_paise, 4 + (luck * number) % 20 as quantity,
               row_number() over (partition by stop.id order by product.id) as position
        from stop
        join visited using (id)
        cross join lateral (
            select p.*, row_number() over (order by p.id) as number
            from product p where p.org_id = stop.org_id and p.active and p.id::text like 'e0000000-%'
        ) as product
        where stop.outcome = 'ORDERED' and (number + luck) % 5 < 2
    ), ordered as (
        insert into sales_order (id, org_id, customer_id, rep_id, visit_id, placed_at, received_at, total_paise)
        select md5('order' || visit_id)::uuid, org_id, shop_id, rep_id, visit_id, at, at, sum(price_paise * quantity)
        from line
        group by visit_id, org_id, shop_id, rep_id, at
    )
    insert into order_line (id, org_id, order_id, position, product_id, product_name, price_paise, quantity)
    select id, org_id, md5('order' || visit_id)::uuid, position, product_id, product_name, price_paise, quantity
    from line;

    -- The office confirms an order on the day it comes in, and packs it on the next.
    update sales_order set status = case when placed_at < today.midnight - interval '1 day' then 'PACKED' else 'CONFIRMED' end
    from (select date_trunc('day', now() at time zone 'Asia/Kolkata') at time zone 'Asia/Kolkata' as midnight) as today
    where org_id = 'a0000000-0000-0000-0000-000000000001' and (
        (status = 'NEW' and placed_at < today.midnight)
        or (status = 'CONFIRMED' and placed_at < today.midnight - interval '1 day'));

    insert into phone_sync as phone (org_id, rep_id, synced_at)
    select org_id, id, now() - (right(phone, 1)::int * 9) * interval '1 minute'
    from app_user where phone between '9822055541' and '9822055544'
    on conflict (org_id, rep_id) do update set synced_at = greatest(phone.synced_at, excluded.synced_at)
$$;

select refresh_demo();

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
