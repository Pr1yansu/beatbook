-- A Google, GitHub or Facebook account that somebody connected. It never makes a person:
-- an admin adds people, and they connect an account after signing in with their PIN once.
create table social_account (
    id         uuid primary key,
    org_id     uuid        not null references organization,
    user_id    uuid        not null references app_user on delete cascade,
    provider   text        not null check (provider in ('GOOGLE', 'GITHUB', 'FACEBOOK')),
    -- Their number for the account. A name or an email can change hands, this cannot.
    subject    text        not null,
    label      text        not null,
    created_at timestamptz not null default now(),
    unique (provider, subject)
);

create index social_account_user on social_account (user_id);

alter table social_account enable row level security;
create policy own_org on social_account using (org_id = current_org());

-- Like find_login: signing in has to look past the policy above, and gets two ids and nothing else.
create function find_social_login(login_provider text, login_subject text)
    returns table (user_id uuid, org_id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select u.id, u.org_id
    from social_account s join app_user u on u.id = s.user_id
    where s.provider = login_provider and s.subject = login_subject and u.active
$$;

-- The same for the question whether an account is taken, by anybody in any organisation.
create function social_account_owner(login_provider text, login_subject text)
    returns uuid
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select user_id from social_account where provider = login_provider and subject = login_subject
$$;

revoke execute on function find_social_login(text, text), social_account_owner(text, text) from public;
grant execute on function find_social_login(text, text), social_account_owner(text, text) to beatbook_app;

-- What has to be remembered between two steps of signing in. Every ticket works once and only for minutes.
-- No row-level security, because nobody is signed in yet. Only hashes are stored.
create table social_ticket (
    hash       text primary key,
    kind       text        not null check (kind in ('START', 'RESULT', 'CONNECT')),
    provider   text        not null,
    client     text,
    challenge  text,
    verifier   text,
    subject    text,
    label      text,
    expires_at timestamptz not null
);

create index social_ticket_expires on social_ticket (expires_at);

grant select, insert, delete on social_account, social_ticket to beatbook_app;
