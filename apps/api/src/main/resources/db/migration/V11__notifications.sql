-- One row for each person who should know. Written in the transaction that caused it.
create table notification (
    id         uuid primary key,
    org_id     uuid        not null references organization,
    person_id  uuid        not null,
    kind       text        not null,
    title      text        not null,
    body       text        not null,
    -- What it is about, so that opening it leads somewhere.
    record_id  uuid        not null,
    -- Reps read theirs on the phone. The office's would only be noise in a phone's list of changes.
    on_phone   boolean     not null,
    created_at timestamptz not null,
    read_at    timestamptz,
    foreign key (org_id, person_id) references app_user (org_id, id)
);

create index notification_person on notification (org_id, person_id, created_at desc);

create constraint trigger log_change after insert or update on notification
    deferrable initially deferred for each row when (new.on_phone) execute function log_change('NOTIFICATION');

alter table notification enable row level security;
create policy own_org on notification using (org_id = current_org());
grant select, insert on notification to beatbook_app;
grant update (read_at) on notification to beatbook_app;
