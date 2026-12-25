-- PLATFORM_OWNER_PHONE and PLATFORM_OWNER_EMAIL. This runs again whenever one of them changes, so a new one replaces
-- the old one, and an empty setting takes the right away. The person signs in like everybody else.
delete from platform_owner;

insert into platform_owner (phone) select '${platform_owner}' where '${platform_owner}' <> '';

delete from platform_owner_account;

insert into platform_owner_account (email)
select lower('${platform_owner_email}') where '${platform_owner_email}' <> '';
