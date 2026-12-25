-- Whoever runs Beatbook may see how all companies together are doing. It is a phone number and not a role,
-- because a role is given by a company's own admin. The app can neither read nor change this table:
-- R__platform_owner.sql fills it from a setting when the API starts.
create table platform_owner (
    phone text primary key check (phone ~ '^[6-9][0-9]{9}$'),
    added text not null check (added in ('SETTING', 'DEMO'))
);

create function is_platform_owner(person uuid)
    returns boolean
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select exists (select from app_user u join platform_owner p on p.phone = u.phone where u.id = person and u.active)
$$;

-- These three look past the policies of every table they read. So they ask who wants to know themselves, and give out
-- totals only: no shop, no order, no message and nobody's name. For anyone else they are empty.

create function platform_days(asking uuid, first date, last date)
    returns table (day date, orders bigint, sales_paise bigint, visits bigint, people bigint)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    with ordered as (
        select (placed_at at time zone 'Asia/Kolkata')::date as day, count(*) as orders, sum(total_paise) as sales_paise
        from sales_order
        where placed_at >= first::timestamp at time zone 'Asia/Kolkata'
          and placed_at < (last + 1)::timestamp at time zone 'Asia/Kolkata'
        group by 1
    ), visited as (
        select (checked_in_at at time zone 'Asia/Kolkata')::date as day, count(*) as visits, count(distinct rep_id) as people
        from visit
        where checked_in_at >= first::timestamp at time zone 'Asia/Kolkata'
          and checked_in_at < (last + 1)::timestamp at time zone 'Asia/Kolkata'
        group by 1
    )
    select d::date, coalesce(o.orders, 0), coalesce(o.sales_paise, 0)::bigint, coalesce(v.visits, 0), coalesce(v.people, 0)
    from generate_series(first::timestamp, last::timestamp, interval '1 day') as d
    left join ordered o on o.day = d::date
    left join visited v on v.day = d::date
    where is_platform_owner(asking)
    order by d
$$;

create function platform_companies(asking uuid, first date, last date)
    returns table (name text, since timestamptz, people bigint, working bigint, shops bigint,
                   orders bigint, sales_paise bigint, last_seen timestamptz)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select o.name, o.created_at,
           (select count(*) from app_user u where u.org_id = o.id and u.active),
           (select count(distinct v.rep_id) from visit v where v.org_id = o.id
                and v.checked_in_at >= first::timestamp at time zone 'Asia/Kolkata'
                and v.checked_in_at < (last + 1)::timestamp at time zone 'Asia/Kolkata'),
           (select count(*) from customer c where c.org_id = o.id),
           sold.orders, sold.sales_paise,
           greatest((select max(v.checked_in_at) from visit v where v.org_id = o.id),
                    (select max(s.placed_at) from sales_order s where s.org_id = o.id),
                    (select max(p.synced_at) from phone_sync p where p.org_id = o.id))
    from organization o
    cross join lateral (
        select count(*) as orders, coalesce(sum(s.total_paise), 0)::bigint as sales_paise
        from sales_order s
        where s.org_id = o.id
          and s.placed_at >= first::timestamp at time zone 'Asia/Kolkata'
          and s.placed_at < (last + 1)::timestamp at time zone 'Asia/Kolkata'
    ) as sold
    where is_platform_owner(asking)
    order by sold.sales_paise desc, o.name
$$;

create function platform_health(asking uuid, first date, last date)
    returns table (phones bigint, operations bigint, refused bigint, conflicts bigint, conflicts_open bigint,
                   messages bigint, messages_failed bigint)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    with period as (
        select first::timestamp at time zone 'Asia/Kolkata' as begins,
               (last + 1)::timestamp at time zone 'Asia/Kolkata' as ends
    )
    select (select count(*) from phone_sync where synced_at >= begins and synced_at < ends),
           sent.operations, sent.refused,
           (select count(*) from sync_conflict where created_at >= begins and created_at < ends),
           (select count(*) from sync_conflict where resolved_at is null),
           said.messages, said.failed
    from period
    cross join lateral (
        select count(*) as operations, count(*) filter (where status = 'REFUSED') as refused
        from sync_operation where received_at >= begins and received_at < ends
    ) as sent
    cross join lateral (
        select count(*) as messages, count(*) filter (where status = 'FAILED') as failed
        from message where direction = 'OUT' and created_at >= begins and created_at < ends
    ) as said
    where is_platform_owner(asking)
$$;

revoke execute on function is_platform_owner(uuid), platform_days(uuid, date, date),
    platform_companies(uuid, date, date), platform_health(uuid, date, date) from public;
grant execute on function is_platform_owner(uuid), platform_days(uuid, date, date),
    platform_companies(uuid, date, date), platform_health(uuid, date, date) to beatbook_app;

-- The indexes made for one company begin with its id, so they don't help here.
create index sales_order_placed on sales_order (placed_at);
create index visit_checked_in on visit (checked_in_at);
