-- Hosted databases come with an owner only. This adds the weaker user the API connects as, and keeps its password
-- the same as the API's. It has to be made here and not in Neon's console, whose users skip row-level security.
do $$
begin
    if not exists (select from pg_roles where rolname = 'beatbook_app') then
        create role beatbook_app login;
    end if;
    alter role beatbook_app password '${app_password}';
end
$$;
