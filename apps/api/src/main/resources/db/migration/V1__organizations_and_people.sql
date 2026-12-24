-- The organisation the current connection is working for.
-- TenantDataSource sets it each time the app borrows a connection.
create function current_org() returns uuid
    language sql stable
    return nullif(current_setting('app.org_id', true), '')::uuid;

create table organization (
    id         uuid primary key,
    name       text        not null,
    created_at timestamptz not null default now()
);

create table app_user (
    id            uuid primary key,
    org_id        uuid        not null references organization,
    name          text        not null,
    phone         text        not null unique,
    role          text        not null check (role in ('ADMIN', 'MANAGER', 'OFFICE', 'REP')),
    area          text,
    pin_hash      text        not null,
    active        boolean     not null default true,
    failed_logins int         not null default 0,
    locked_until  timestamptz,
    created_at    timestamptz not null default now()
);

create index app_user_org on app_user (org_id);

-- No row-level security here: a refresh token is looked up before we know
-- which organisation is calling. Only hashes are stored.
create table refresh_token (
    id         uuid primary key,
    family_id  uuid        not null,
    user_id    uuid        not null references app_user on delete cascade,
    org_id     uuid        not null references organization,
    token_hash text        not null unique,
    expires_at timestamptz not null,
    used_at    timestamptz,
    revoked    boolean     not null default false
);

create index refresh_token_family on refresh_token (family_id);

alter table organization enable row level security;
alter table app_user enable row level security;

create policy own_org on organization using (id = current_org());
create policy own_org on app_user using (org_id = current_org());

-- Login starts with only a phone number, so it has to look past the policy above.
-- This returns two ids and nothing else.
create function find_login(login_phone text)
    returns table (user_id uuid, org_id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select u.id, u.org_id from app_user u where u.phone = login_phone and u.active
$$;

revoke execute on function find_login(text) from public;
grant execute on function find_login(text) to beatbook_app;

grant select on organization to beatbook_app;
grant select, insert, update on app_user, refresh_token to beatbook_app;
