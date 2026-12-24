-- Hands out change numbers, one organisation at a time.
create table change_counter (
    org_id uuid primary key references organization,
    last   bigint not null
);

-- When each record last changed. A phone asks for everything after the last number it saw.
-- One row per record, so this never grows larger than the data itself.
create table change_log (
    org_id    uuid   not null references organization,
    type      text   not null,
    record_id uuid   not null,
    number    bigint not null,
    primary key (org_id, type, record_id)
);

create unique index change_log_number on change_log (org_id, number);

-- Taking a number locks the counter until the transaction commits. Numbers therefore become visible
-- in order, and a phone can never read number 8 and miss a number 7 that commits a moment later.
create function log_change() returns trigger
    language plpgsql security definer
    set search_path = public, pg_temp
as $$
declare
    changed record;
    next    bigint;
begin
    if tg_op = 'DELETE' then changed := old; else changed := new; end if;

    insert into change_counter (org_id, last) values (changed.org_id, 1)
    on conflict (org_id) do update set last = change_counter.last + 1
    returning last into next;

    insert into change_log (org_id, type, record_id, number) values (changed.org_id, tg_argv[0], changed.id, next)
    on conflict (org_id, type, record_id) do update set number = excluded.number;
    return null;
end
$$;

-- Deferred, so the counter is locked last and only for the moment of the commit.
-- Taking it earlier would make writers queue, and could deadlock with the rows they still have to lock.
create constraint trigger log_change after insert or update or delete on customer
    deferrable initially deferred for each row execute function log_change('CUSTOMER');
create constraint trigger log_change after insert or update or delete on lead
    deferrable initially deferred for each row execute function log_change('LEAD');
create constraint trigger log_change after insert or update or delete on product
    deferrable initially deferred for each row execute function log_change('PRODUCT');
create constraint trigger log_change after insert or update or delete on route_stop
    deferrable initially deferred for each row execute function log_change('ROUTE_STOP');
create constraint trigger log_change after insert or update or delete on visit
    deferrable initially deferred for each row execute function log_change('VISIT');
create constraint trigger log_change after insert or update or delete on sales_order
    deferrable initially deferred for each row execute function log_change('ORDER');

-- Records that were here before the log.
insert into change_log (org_id, type, record_id, number)
select org_id, type, id, row_number() over (partition by org_id order by type, id)
from (select org_id, 'CUSTOMER' as type, id from customer
      union all select org_id, 'LEAD', id from lead
      union all select org_id, 'PRODUCT', id from product
      union all select org_id, 'ROUTE_STOP', id from route_stop
      union all select org_id, 'VISIT', id from visit
      union all select org_id, 'ORDER', id from sales_order) as existing;

insert into change_counter (org_id, last) select org_id, max(number) from change_log group by org_id;

-- What we answered to each operation a phone sent. A repeat gets the same answer and changes nothing.
create table sync_operation (
    org_id      uuid        not null references organization,
    id          uuid        not null,
    rep_id      uuid        not null,
    type        text        not null,
    status      text        not null check (status in ('APPLIED', 'NEEDS_OFFICE', 'REFUSED')),
    message     text,
    received_at timestamptz not null,
    primary key (org_id, id),
    foreign key (org_id, rep_id) references app_user (org_id, id)
);

create table phone_sync (
    org_id    uuid        not null references organization,
    rep_id    uuid        not null,
    synced_at timestamptz not null,
    primary key (org_id, rep_id),
    foreign key (org_id, rep_id) references app_user (org_id, id)
);

-- A rep and the office changed the same field to different things. A manager picks one.
create table sync_conflict (
    id          uuid primary key,
    org_id      uuid        not null references organization,
    record_type text        not null,
    record_id   uuid        not null,
    field       text        not null,
    rep_id      uuid        not null,
    rep_value   text,
    created_at  timestamptz not null,
    resolved_at timestamptz,
    resolved_by uuid,
    kept_rep    boolean,
    foreign key (org_id, rep_id) references app_user (org_id, id),
    foreign key (org_id, resolved_by) references app_user (org_id, id)
);

-- One open question per field and rep. If the rep changes their mind, the question is updated.
create unique index sync_conflict_open on sync_conflict (org_id, record_type, record_id, field, rep_id)
    where resolved_at is null;

create constraint trigger log_change after insert or update or delete on sync_conflict
    deferrable initially deferred for each row execute function log_change('CONFLICT');

alter table change_counter enable row level security;
alter table change_log enable row level security;
alter table sync_operation enable row level security;
alter table phone_sync enable row level security;
alter table sync_conflict enable row level security;
create policy own_org on change_log using (org_id = current_org());
create policy own_org on sync_operation using (org_id = current_org());
create policy own_org on phone_sync using (org_id = current_org());
create policy own_org on sync_conflict using (org_id = current_org());

-- Only the trigger writes the log.
grant select on change_log to beatbook_app;
grant select, insert on sync_operation to beatbook_app;
grant select, insert, update on phone_sync, sync_conflict to beatbook_app;
grant insert, delete on route_stop to beatbook_app;
