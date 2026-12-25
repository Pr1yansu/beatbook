-- Everybody knows the PINs of a public demo. Nothing private may be tied to the people of such a company.
alter table organization add column shared boolean not null default false;

-- Whoever runs Beatbook can also be known by a Google account. R__platform_owner.sql fills this from a setting.
create table platform_owner_account (
    email text primary key check (email = lower(email))
);

-- May say yes or no to new companies. Seeing the totals is not enough for that, because the demo's owner sees them too.
create function approves_companies(person uuid)
    returns boolean
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select exists (
        select from app_user u join organization o on o.id = u.org_id
        where u.id = person and u.active and not o.shared and (
            exists (select from platform_owner p where p.phone = u.phone and p.added = 'SETTING')
            or exists (select from social_account s join platform_owner_account a on a.email = lower(s.label)
                       where s.user_id = u.id and s.provider = 'GOOGLE')
        )
    )
$$;

create or replace function is_platform_owner(person uuid)
    returns boolean
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select approves_companies(person)
        or exists (select from app_user u join platform_owner p on p.phone = u.phone where u.id = person and u.active)
$$;

-- An account that is connected to a person everybody can sign in as belongs to nobody.
create or replace function find_social_login(login_provider text, login_subject text)
    returns table (user_id uuid, org_id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select u.id, u.org_id
    from social_account s join app_user u on u.id = s.user_id join organization o on o.id = u.org_id
    where s.provider = login_provider and s.subject = login_subject and u.active and not o.shared
$$;

-- A company that somebody wants to open. Until it is approved, neither the company nor the person exists.
create table company_request (
    id           uuid primary key,
    company      text        not null,
    person       text        not null,
    phone        text        not null,
    -- Goes to the person when they are approved, and is forgotten here.
    pin_hash     text,
    -- The account they registered with, if any.
    provider     text,
    subject      text,
    label        text,
    -- Whoever asked keeps the receipt, and can look at the answer with it.
    receipt_hash text        not null unique,
    status       text        not null default 'WAITING' check (status in ('WAITING', 'APPROVED', 'DECLINED')),
    created_at   timestamptz not null,
    mailed_at    timestamptz,
    decided_at   timestamptz
);

create index company_request_waiting on company_request (created_at) where status = 'WAITING';

-- No row-level security, because a request belongs to no company yet. The app can't read the PINs, and can't decide.
grant insert on company_request to beatbook_app;
grant select (id, company, person, phone, provider, subject, label, receipt_hash, status, created_at, mailed_at, decided_at)
    on company_request to beatbook_app;
grant update (receipt_hash, mailed_at) on company_request to beatbook_app;

-- Makes the company and its first admin. This and decline_company also forget what was decided long ago, so no phone
-- number is kept without a reason. The app can't call this one, only the two below that check who is asking.
create function open_company(request uuid)
    returns uuid
    language plpgsql security definer
    set search_path = public, pg_temp
as $$
declare
    asked   company_request;
    company uuid := gen_random_uuid();
    admin   uuid := gen_random_uuid();
begin
    select * into asked from company_request where id = request and status = 'WAITING' for update;
    if not found then
        return null;
    end if;

    insert into organization (id, name) values (company, asked.company);
    insert into app_user (id, org_id, name, phone, role, pin_hash)
    values (admin, company, asked.person, asked.phone, 'ADMIN', asked.pin_hash);

    if asked.subject is not null then
        insert into social_account as known (id, org_id, user_id, provider, subject, label)
        values (gen_random_uuid(), company, admin, asked.provider, asked.subject, asked.label)
        on conflict (provider, subject) do update
            set org_id = excluded.org_id, user_id = excluded.user_id, label = excluded.label
            where (select shared from organization where id = known.org_id);
    end if;

    delete from company_request where decided_at < now() - interval '30 days';
    update company_request set status = 'APPROVED', pin_hash = null, decided_at = now() where id = request;
    return admin;
end
$$;

create function approve_company(asking uuid, request uuid)
    returns uuid
    language sql volatile security definer
    set search_path = public, pg_temp
as $$
    select open_company(request) where approves_companies(asking)
$$;

-- Whoever runs Beatbook needs nobody's approval.
create function open_owners_company(request uuid)
    returns uuid
    language sql volatile security definer
    set search_path = public, pg_temp
as $$
    select open_company(r.id)
    from company_request r join platform_owner_account a on a.email = lower(r.label)
    where r.id = request and r.provider = 'GOOGLE'
$$;

create function decline_company(asking uuid, request uuid)
    returns uuid
    language plpgsql volatile security definer
    set search_path = public, pg_temp
as $$
begin
    if not approves_companies(asking) then
        return null;
    end if;
    delete from company_request where decided_at < now() - interval '30 days';
    update company_request set status = 'DECLINED', pin_hash = null, decided_at = now()
    where id = request and status = 'WAITING';
    return case when found then request end;
end
$$;

-- Who should hear about a new request, and where they work.
create function company_approvers()
    returns table (user_id uuid, org_id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select id, app_user.org_id from app_user where approves_companies(id)
$$;

revoke execute on function approves_companies(uuid), open_company(uuid), approve_company(uuid, uuid),
    open_owners_company(uuid), decline_company(uuid, uuid), company_approvers() from public;
grant execute on function approves_companies(uuid), approve_company(uuid, uuid), open_owners_company(uuid),
    decline_company(uuid, uuid), company_approvers() to beatbook_app;
