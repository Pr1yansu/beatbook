-- The WhatsApp number each organisation sends from.
create table whatsapp_account (
    org_id          uuid primary key references organization,
    phone_number_id text not null unique,
    display_number  text not null
);

-- Doubles as the outbox: an outgoing message is saved as QUEUED together with whatever caused it,
-- and sent after that has committed.
create table message (
    id          uuid primary key,
    org_id      uuid        not null references organization,
    customer_id uuid        not null,
    direction   text        not null check (direction in ('OUT', 'IN')),
    body        text        not null,
    -- The approved template to use, and its values. Empty for an ordinary reply.
    template    text,
    parameters  text[],
    status      text        not null check (status in ('QUEUED', 'SENT', 'DELIVERED', 'READ', 'FAILED', 'RECEIVED')),
    provider_id text,
    created_at  timestamptz not null,
    attempts    int         not null default 0,
    try_after   timestamptz,
    foreign key (org_id, customer_id) references customer (org_id, id),
    -- WhatsApp may deliver the same message to us more than once.
    unique (org_id, provider_id)
);

create index message_customer on message (org_id, customer_id, created_at desc);
create index message_queue on message (try_after) where status = 'QUEUED';

alter table whatsapp_account enable row level security;
alter table message enable row level security;
create policy own_org on whatsapp_account using (org_id = current_org());
create policy own_org on message using (org_id = current_org());

-- The sender works for every organisation, and a webhook names only a phone number.
-- Like find_login, these return ids and nothing else.
create function queued_messages(now timestamptz)
    returns table (org_id uuid, message_id uuid)
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select m.org_id, m.id from message m where m.status = 'QUEUED' and m.try_after <= now order by m.try_after limit 50
$$;

create function find_whatsapp_org(number_id text) returns uuid
    language sql stable security definer
    set search_path = public, pg_temp
as $$
    select a.org_id from whatsapp_account a where a.phone_number_id = number_id
$$;

revoke execute on function queued_messages(timestamptz), find_whatsapp_org(text) from public;
grant execute on function queued_messages(timestamptz), find_whatsapp_org(text) to beatbook_app;
grant select on whatsapp_account to beatbook_app;
grant select, insert, update on message to beatbook_app;
