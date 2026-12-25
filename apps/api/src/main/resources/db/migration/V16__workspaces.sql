-- Every company has a workspace of its own, and whoever runs Beatbook looks after all of them.

-- A paused company keeps everything it has, but nobody can sign in to it until it is opened again.
alter table organization add column paused_at timestamptz;

-- Admins may rename their own company. The policy keeps them away from every other one.
grant update (name) on organization to beatbook_app;

-- The public demo has no owner of its own any more. So whoever runs Beatbook sees the totals and also decides who may
-- join, and one question is enough for both.
delete from platform_owner where added = 'DEMO';
alter table platform_owner drop column added;

create or replace function is_platform_owner(person uuid)
    returns boolean
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select exists (
        select from app_user u join organization o on o.id = u.org_id
        where u.id = person and u.active and not o.shared and (
            exists (select from platform_owner p where p.phone = u.phone)
            or exists (select from social_account s join platform_owner_account a on a.email = lower(s.label)
                       where s.user_id = u.id and s.provider = 'GOOGLE')
        )
    )
$$;

create or replace function approve_company(asking uuid, request uuid)
    returns uuid
    language sql volatile security definer
    set search_path = public, pg_temp
as $$
    select open_company(request) where is_platform_owner(asking)
$$;

create or replace function decline_company(asking uuid, request uuid)
    returns uuid
    language plpgsql volatile security definer
    set search_path = public, pg_temp
as $$
begin
    if not is_platform_owner(asking) then
        return null;
    end if;
    delete from company_request where decided_at < now() - interval '30 days';
    update company_request set status = 'DECLINED', pin_hash = null, decided_at = now()
    where id = request and status = 'WAITING';
    return case when found then request end;
end
$$;

create or replace function company_approvers()
    returns table (user_id uuid, org_id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select id, app_user.org_id from app_user where is_platform_owner(id)
$$;

drop function approves_companies(uuid);

-- The demo's sales are made up, so they don't count.
create or replace function platform_orgs(asking uuid)
    returns table (id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select id from organization where not shared and is_platform_owner(asking)
$$;

-- Who works with Beatbook and whom to call there. Like the totals, this is empty for anybody else.
create function platform_workspaces(asking uuid)
    returns table (id uuid, name text, since timestamptz, paused_at timestamptz, demo boolean, own boolean,
                   admin text, admin_phone text, people bigint, shops bigint, last_seen timestamptz)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select o.id, o.name, o.created_at, o.paused_at, o.shared,
           o.id = (select u.org_id from app_user u where u.id = asking),
           first.name, first.phone,
           (select count(*) from app_user u where u.org_id = o.id and u.active),
           (select count(*) from customer c where c.org_id = o.id),
           greatest((select max(v.checked_in_at) from visit v where v.org_id = o.id),
                    (select max(s.placed_at) from sales_order s where s.org_id = o.id),
                    (select max(p.synced_at) from phone_sync p where p.org_id = o.id))
    from organization o
    left join lateral (
        select u.name, u.phone from app_user u
        where u.org_id = o.id and u.role = 'ADMIN' and u.active
        order by u.created_at, u.name limit 1
    ) as first on true
    where is_platform_owner(asking)
    order by o.shared, o.created_at desc
$$;

-- Nobody can pause the company they work in themselves, or they would lock themselves out.
create function pause_company(asking uuid, company uuid, pause boolean)
    returns uuid
    language sql volatile security definer
    set search_path = public, pg_temp
as $$
    update organization set paused_at = case when pause then coalesce(paused_at, now()) end
    where id = company and not shared and is_platform_owner(asking)
      and id <> (select org_id from app_user where app_user.id = asking)
    returning id
$$;

-- Somebody of the public demo, for visitors who want to look around. Empty where there is no demo.
create function find_demo_login(wanted text)
    returns table (user_id uuid, org_id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select u.id, u.org_id
    from app_user u join organization o on o.id = u.org_id
    where o.shared and u.active and u.role = wanted
    order by u.phone limit 1
$$;

-- Does nothing. Where there is a demo, R__demo_history.sql replaces it with one that keeps the demo up to date.
create function refresh_demo()
    returns void
    language sql volatile security definer
    set search_path = public, pg_temp
as $$
    select
$$;

revoke execute on function platform_workspaces(uuid), pause_company(uuid, uuid, boolean), find_demo_login(text),
    refresh_demo() from public;
grant execute on function platform_workspaces(uuid), pause_company(uuid, uuid, boolean), find_demo_login(text),
    refresh_demo() to beatbook_app;
