-- The phone number in PLATFORM_OWNER_PHONE. This runs again whenever that setting changes, so a new number replaces
-- the old one, and an empty setting takes the right away. The person signs in like everybody else.
delete from platform_owner where added = 'SETTING';

insert into platform_owner (phone, added)
select '${platform_owner}', 'SETTING' where '${platform_owner}' <> ''
on conflict do nothing;
