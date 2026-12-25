-- The demo's owner is somebody everybody can sign in as. So they see the totals of the demo's companies and never those
-- of a company that really works with Beatbook. For anyone who doesn't run Beatbook this is empty.
create function platform_orgs(asking uuid)
    returns table (id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select o.id
    from organization o, app_user u join organization own on own.id = u.org_id
    where u.id = asking and is_platform_owner(asking) and (o.shared or not own.shared)
$$;

revoke execute on function platform_orgs(uuid) from public;

-- The same three as in V13, now only for those companies.

create or replace function platform_days(asking uuid, first date, last date)
    returns table (day date, orders bigint, sales_paise bigint, visits bigint, people bigint)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    with ordered as (
        select (placed_at at time zone 'Asia/Kolkata')::date as day, count(*) as orders, sum(total_paise) as sales_paise
        from sales_order
        where placed_at >= first::timestamp at time zone 'Asia/Kolkata'
          and placed_at < (last + 1)::timestamp at time zone 'Asia/Kolkata'
          and org_id in (select id from platform_orgs(asking))
        group by 1
    ), visited as (
        select (checked_in_at at time zone 'Asia/Kolkata')::date as day, count(*) as visits, count(distinct rep_id) as people
        from visit
        where checked_in_at >= first::timestamp at time zone 'Asia/Kolkata'
          and checked_in_at < (last + 1)::timestamp at time zone 'Asia/Kolkata'
          and org_id in (select id from platform_orgs(asking))
        group by 1
    )
    select d::date, coalesce(o.orders, 0), coalesce(o.sales_paise, 0)::bigint, coalesce(v.visits, 0), coalesce(v.people, 0)
    from generate_series(first::timestamp, last::timestamp, interval '1 day') as d
    left join ordered o on o.day = d::date
    left join visited v on v.day = d::date
    where is_platform_owner(asking)
    order by d
$$;

create or replace function platform_companies(asking uuid, first date, last date)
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
    where o.id in (select id from platform_orgs(asking))
    order by sold.sales_paise desc, o.name
$$;

create or replace function platform_health(asking uuid, first date, last date)
    returns table (phones bigint, operations bigint, refused bigint, conflicts bigint, conflicts_open bigint,
                   messages bigint, messages_failed bigint)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    with period as (
        select first::timestamp at time zone 'Asia/Kolkata' as begins,
               (last + 1)::timestamp at time zone 'Asia/Kolkata' as ends
    )
    select (select count(*) from phone_sync where synced_at >= begins and synced_at < ends
                and org_id in (select id from platform_orgs(asking))),
           sent.operations, sent.refused,
           (select count(*) from sync_conflict where created_at >= begins and created_at < ends
                and org_id in (select id from platform_orgs(asking))),
           (select count(*) from sync_conflict where resolved_at is null
                and org_id in (select id from platform_orgs(asking))),
           said.messages, said.failed
    from period
    cross join lateral (
        select count(*) as operations, count(*) filter (where status = 'REFUSED') as refused
        from sync_operation where received_at >= begins and received_at < ends
          and org_id in (select id from platform_orgs(asking))
    ) as sent
    cross join lateral (
        select count(*) as messages, count(*) filter (where status = 'FAILED') as failed
        from message where direction = 'OUT' and created_at >= begins and created_at < ends
          and org_id in (select id from platform_orgs(asking))
    ) as said
    where is_platform_owner(asking)
$$;

